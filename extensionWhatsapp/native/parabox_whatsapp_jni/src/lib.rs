mod mapper;

use anyhow::{Result, anyhow};
use base64::Engine as _;
use jni::{
    JNIEnv, JavaVM,
    objects::{GlobalRef, JClass, JObject, JString, JValue},
    sys::{jboolean, jstring},
};
use mapper::{MappedPayload, map_proto_message};
use serde::Deserialize;
use serde_json::{Value, json};
use std::{
    collections::HashMap,
    path::PathBuf,
    str::FromStr,
    sync::{Arc, Mutex, OnceLock},
};
use tokio::runtime::Runtime;
use whatsapp_rust::{
    download::{DownloadLimits, DownloadParams},
    features::{
        GroupCreateOptions, GroupParticipantOptions, ProfilePictureRequest, ProfilePictureTarget,
        ProfilePictureType,
    },
    pair_code::PairCodeOptions,
    prelude::*,
    send::RevokeType,
    upload::UploadOptions,
    wacore::download::MediaType,
    wacore_binary::JidExt,
    waproto::whatsapp as wa,
};

struct CallbackBridge {
    vm: JavaVM,
    callback: GlobalRef,
}

struct AccountEntry {
    client: Arc<Client>,
    bot_handle: Mutex<Option<BotHandle>>,
}

static RUNTIME: OnceLock<Runtime> = OnceLock::new();
static CALLBACK: OnceLock<Mutex<Option<CallbackBridge>>> = OnceLock::new();
static ACCOUNTS: OnceLock<Mutex<HashMap<String, Arc<AccountEntry>>>> = OnceLock::new();

fn runtime() -> &'static Runtime {
    RUNTIME.get_or_init(|| {
        tokio::runtime::Builder::new_multi_thread()
            .enable_all()
            .worker_threads(2)
            .thread_name("parabox-wa-rt")
            .build()
            .expect("failed to build tokio runtime")
    })
}

fn accounts() -> &'static Mutex<HashMap<String, Arc<AccountEntry>>> {
    ACCOUNTS.get_or_init(|| Mutex::new(HashMap::new()))
}

fn emit_event(account_id: &str, payload: Value) {
    let Some(lock) = CALLBACK.get() else {
        return;
    };
    let guard = lock.lock().unwrap_or_else(|e| e.into_inner());
    let Some(bridge) = guard.as_ref() else {
        return;
    };
    let json_str = payload.to_string();
    if let Ok(mut env) = bridge.vm.attach_current_thread() {
        if let (Ok(j_acc), Ok(j_evt)) = (env.new_string(account_id), env.new_string(&json_str)) {
            let _ = env.call_method(
                bridge.callback.as_obj(),
                "onNativeEvent",
                "(Ljava/lang/String;Ljava/lang/String;)V",
                &[JValue::Object(&j_acc), JValue::Object(&j_evt)],
            );
            if env.exception_check().unwrap_or(false) {
                let _ = env.exception_clear();
            }
        }
    }
}

fn jstr(env: &mut JNIEnv, s: JString) -> String {
    env.get_string(&s)
        .map(|v| v.to_string_lossy().into_owned())
        .unwrap_or_default()
}

fn to_jstring(env: &mut JNIEnv, s: &str) -> jstring {
    env.new_string(s)
        .map(|v| v.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

fn ok_json(extra: Value) -> String {
    let mut map = match extra {
        Value::Object(m) => m,
        _ => serde_json::Map::new(),
    };
    map.insert("ok".to_string(), Value::Bool(true));
    Value::Object(map).to_string()
}

fn err_json(msg: impl ToString) -> String {
    json!({
        "ok": false,
        "error": msg.to_string(),
    })
    .to_string()
}

fn get_client(account_id: &str) -> Result<Arc<Client>> {
    let guard = accounts().lock().unwrap_or_else(|e| e.into_inner());
    guard
        .get(account_id)
        .map(|e| e.client.clone())
        .ok_or_else(|| anyhow!("Account not active: {account_id}"))
}

async fn stop_account_internal(account_id: &str) {
    let removed = {
        let mut guard = accounts().lock().unwrap_or_else(|e| e.into_inner());
        guard.remove(account_id)
    };
    if let Some(entry) = removed {
        let handle = {
            let mut h_guard = entry.bot_handle.lock().unwrap_or_else(|e| e.into_inner());
            h_guard.take()
        };
        if let Some(h) = handle {
            let _ = h.shutdown().await;
        }
    }
}

async fn start_account_internal(
    account_id: String,
    data_dir: String,
    pair_phone: Option<String>,
) -> Result<()> {
    stop_account_internal(&account_id).await;

    let dir = PathBuf::from(&data_dir);
    tokio::fs::create_dir_all(&dir).await?;
    let db_path = dir.join("whatsapp.db");
    let db_str = db_path
        .to_str()
        .ok_or_else(|| anyhow!("Invalid db path"))?;

    let backend = SqliteStore::open(db_str).await?;
    let acc_for_events = account_id.clone();

    let mut builder = Bot::builder()
        .with_backend(backend)
        .on_event(move |event, client| {
            let acc = acc_for_events.clone();
            async move {
                handle_wa_event(&acc, &event, &client).await;
            }
        });

    if let Some(phone) = pair_phone {
        builder = builder.with_pair_code(PairCodeOptions {
            phone_number: phone,
            ..Default::default()
        });
    }

    let bot = builder.build().await?;
    let client = bot.client();
    let handle = bot.spawn();

    let entry = Arc::new(AccountEntry {
        client,
        bot_handle: Mutex::new(Some(handle)),
    });
    accounts()
        .lock()
        .unwrap_or_else(|e| e.into_inner())
        .insert(account_id, entry);

    Ok(())
}

async fn handle_wa_event(account_id: &str, event: &Event, client: &Arc<Client>) {
    match event {
        Event::PairingQrCode(qr) => {
            emit_event(
                account_id,
                json!({
                    "type": "qr_code",
                    "code": qr.code,
                    "timeout_seconds": qr.timeout.as_secs(),
                }),
            );
        }
        Event::PairingCode(pc) => {
            emit_event(
                account_id,
                json!({
                    "type": "pair_code",
                    "code": pc.code,
                    "timeout_seconds": pc.timeout.as_secs(),
                }),
            );
        }
        Event::PairSuccess(ps) => {
            emit_event(
                account_id,
                json!({
                    "type": "pair_success",
                    "jid": ps.id.to_string(),
                    "push_name": ps.business_name,
                }),
            );
        }
        Event::PairError(pe) => {
            emit_event(
                account_id,
                json!({
                    "type": "error",
                    "message": pe.error,
                }),
            );
        }
        Event::PairingCodeError(pe) => {
            emit_event(
                account_id,
                json!({
                    "type": "error",
                    "message": format!("{pe:?}"),
                }),
            );
        }
        Event::Connected(_) => {
            let jid = client.pn().map(|j| j.to_string()).unwrap_or_default();
            let push_name = client.push_name();
            emit_event(
                account_id,
                json!({
                    "type": "connected",
                    "jid": jid,
                    "push_name": push_name,
                }),
            );
        }
        Event::Disconnected(d) => {
            emit_event(
                account_id,
                json!({
                    "type": "disconnected",
                    "reason": format!("{d:?}"),
                }),
            );
        }
        Event::LoggedOut(lo) => {
            emit_event(
                account_id,
                json!({
                    "type": "logged_out",
                    "reason": format!("{lo:?}"),
                }),
            );
        }
        Event::TemporaryBan(ban) => {
            emit_event(
                account_id,
                json!({
                    "type": "restriction",
                    "reason": format!("Temporary ban: {ban:?}"),
                }),
            );
        }
        Event::ClientOutdated(_) => {
            emit_event(
                account_id,
                json!({
                    "type": "restriction",
                    "reason": "WhatsApp client version outdated",
                }),
            );
        }
        Event::Messages(batch) => {
            for inbound in batch.iter() {
                let info = &inbound.info;
                let chat_jid = info.source.chat.to_string();
                let sender_jid = info.source.sender.to_string();
                let ts_ms = info.timestamp.as_millis();
                match map_proto_message(
                    &info.id,
                    &chat_jid,
                    &sender_jid,
                    &info.push_name,
                    "",
                    info.source.is_group,
                    info.source.is_from_me,
                    ts_ms,
                    &inbound.message,
                ) {
                    MappedPayload::Message(val) => {
                        emit_event(
                            account_id,
                            json!({
                                "type": "message",
                                "is_history_sync": false,
                                "message": val,
                            }),
                        );
                    }
                    MappedPayload::Revoke {
                        chat_jid,
                        message_id,
                    } => {
                        emit_event(
                            account_id,
                            json!({
                                "type": "message_revoked",
                                "chat_jid": chat_jid,
                                "message_id": message_id,
                            }),
                        );
                    }
                    MappedPayload::Ignore => {}
                }
            }
        }
        Event::HistorySync(lazy) => {
            if let Some(sync) = lazy.get() {
                let mut chats_json = Vec::new();
                let mut contacts_json = Vec::new();

                for pn in &sync.pushnames {
                    if let Some(jid) = pn.id.as_deref().filter(|s| !s.is_empty()) {
                        contacts_json.push(json!({
                            "jid": jid,
                            "name": "",
                            "push_name": pn.pushname.as_deref().unwrap_or_default(),
                            "phone": jid.split('@').next().unwrap_or_default(),
                        }));
                    }
                }

                for conv in &sync.conversations {
                    let chat_jid = conv.id.clone();
                    if chat_jid.is_empty() {
                        continue;
                    }
                    let is_group = chat_jid.ends_with("@g.us");
                    let chat_name = conv
                        .name
                        .as_deref()
                        .or(conv.display_name.as_deref())
                        .unwrap_or_default()
                        .to_string();
                    let last_ts = conv.conversation_timestamp.unwrap_or(0) as i64 * 1000;
                    chats_json.push(json!({
                        "jid": chat_jid,
                        "name": chat_name,
                        "is_group": is_group,
                        "last_ts": last_ts,
                    }));

                    for hist_msg in conv.messages.iter().take(50) {
                        let Some(web_msg) = hist_msg.message.as_option() else {
                            continue;
                        };
                        let Some(key) = web_msg.key.as_option() else {
                            continue;
                        };
                        let Some(msg_id) = key.id.as_deref().filter(|s| !s.is_empty()) else {
                            continue;
                        };
                        let Some(proto_msg) = web_msg.message.as_option() else {
                            continue;
                        };
                        let from_me = key.from_me.unwrap_or(false);
                        let sender_jid = key
                            .participant
                            .as_deref()
                            .or(web_msg.participant.as_deref())
                            .unwrap_or(&chat_jid);
                        let sender_name = web_msg.push_name.as_deref().unwrap_or_default();
                        let ts_ms = web_msg.message_timestamp.unwrap_or(0) as i64 * 1000;

                        if let MappedPayload::Message(val) = map_proto_message(
                            msg_id,
                            &chat_jid,
                            sender_jid,
                            sender_name,
                            &chat_name,
                            is_group,
                            from_me,
                            ts_ms,
                            proto_msg,
                        ) {
                            emit_event(
                                account_id,
                                json!({
                                    "type": "message",
                                    "is_history_sync": true,
                                    "message": val,
                                }),
                            );
                        }
                    }
                }

                if !chats_json.is_empty() || !contacts_json.is_empty() {
                    emit_event(
                        account_id,
                        json!({
                            "type": "history_chats",
                            "chats": chats_json,
                            "contacts": contacts_json,
                        }),
                    );
                }
            }
        }
        Event::ContactUpdate(cu) => {
            emit_event(
                account_id,
                json!({
                    "type": "contact_updated",
                    "contact": {
                        "jid": cu.jid.to_string(),
                        "name": cu.action.full_name.as_deref().unwrap_or_default(),
                        "push_name": cu.action.first_name.as_deref().unwrap_or_default(),
                        "phone": cu.jid.user.as_str(),
                    }
                }),
            );
        }
        _ => {}
    }
}

#[derive(Deserialize)]
struct SendMessagePayload {
    chat_jid: String,
    kind: String,
    #[serde(default)]
    text: String,
    #[serde(default)]
    mentioned_jids: Vec<String>,
    #[serde(default)]
    quoted_message_id: Option<String>,
    #[serde(default)]
    quoted_participant_jid: Option<String>,
    #[serde(default)]
    quoted_text: Option<String>,
    #[serde(default)]
    file_path: Option<String>,
    #[serde(default)]
    mimetype: Option<String>,
    #[serde(default)]
    file_name: Option<String>,
    #[serde(default)]
    ptt: bool,
    #[serde(default)]
    duration_seconds: u32,
    #[serde(default)]
    width: u32,
    #[serde(default)]
    height: u32,
    #[serde(default)]
    latitude: Option<f64>,
    #[serde(default)]
    longitude: Option<f64>,
    #[serde(default)]
    location_name: Option<String>,
    #[serde(default)]
    location_address: Option<String>,
    #[serde(default)]
    is_forwarded: bool,
    #[serde(default)]
    gif_playback: bool,
    #[serde(default)]
    jpeg_thumbnail_b64: Option<String>,
}

fn build_context_info(req: &SendMessagePayload) -> Option<wa::ContextInfo> {
    let has_mentions = !req.mentioned_jids.is_empty();
    let has_quote = req
        .quoted_message_id
        .as_deref()
        .is_some_and(|s| !s.is_empty());
    if !has_mentions && !has_quote && !req.is_forwarded {
        return None;
    }
    let mut ctx = wa::ContextInfo::default();
    if has_mentions {
        ctx.mentioned_jid = req.mentioned_jids.clone();
    }
    if has_quote {
        ctx.stanza_id = req.quoted_message_id.clone();
        ctx.participant = req.quoted_participant_jid.clone();
        if let Some(qt) = req.quoted_text.as_deref().filter(|s| !s.is_empty()) {
            let mut qm = wa::Message::default();
            qm.conversation = Some(qt.to_string());
            ctx.quoted_message = Some(qm).into();
        }
    }
    if req.is_forwarded {
        ctx.is_forwarded = Some(true);
        ctx.forwarding_score = Some(1);
    }
    Some(ctx)
}

async fn send_message_internal(account_id: &str, req: SendMessagePayload) -> Result<Value> {
    let client = get_client(account_id)?;
    let to = Jid::from_str(&req.chat_jid).map_err(|e| anyhow!("Invalid chat JID: {e}"))?;
    let ctx = build_context_info(&req);

    let mut msg = wa::Message::default();
    match req.kind.as_str() {
        "text" => {
            if let Some(c) = ctx {
                let mut ext = wa::message::ExtendedTextMessage::default();
                ext.text = Some(req.text.clone());
                ext.context_info = Some(c).into();
                msg.extended_text_message = Some(ext).into();
            } else {
                msg.conversation = Some(req.text.clone());
            }
        }
        "location" => {
            let mut loc = wa::message::LocationMessage::default();
            loc.degrees_latitude = req.latitude;
            loc.degrees_longitude = req.longitude;
            loc.name = req.location_name.clone();
            loc.address = req.location_address.clone();
            if let Some(c) = ctx {
                loc.context_info = Some(c).into();
            }
            msg.location_message = Some(loc).into();
        }
        "image" => {
            let path = req
                .file_path
                .as_deref()
                .ok_or_else(|| anyhow!("Missing file_path for image"))?;
            let bytes = tokio::fs::read(path).await?;
            let uploaded = client
                .upload(bytes, MediaType::Image, UploadOptions::default())
                .await
                .map_err(|e| anyhow!("Upload failed: {e}"))?;
            let mut img = wa::message::ImageMessage::default();
            img.url = Some(uploaded.url);
            img.direct_path = Some(uploaded.direct_path);
            img.media_key = Some(uploaded.media_key.to_vec());
            img.file_enc_sha256 = Some(uploaded.file_enc_sha256.to_vec());
            img.file_sha256 = Some(uploaded.file_sha256.to_vec());
            img.file_length = Some(uploaded.file_length);
            img.media_key_timestamp = Some(uploaded.media_key_timestamp);
            img.mimetype = Some(
                req.mimetype
                    .clone()
                    .unwrap_or_else(|| "image/jpeg".to_string()),
            );
            if !req.text.is_empty() {
                img.caption = Some(req.text.clone());
            }
            if req.width > 0 {
                img.width = Some(req.width);
            }
            if req.height > 0 {
                img.height = Some(req.height);
            }
            if let Some(c) = ctx {
                img.context_info = Some(c).into();
            }
            msg.image_message = Some(img).into();
        }
        "video" => {
            let path = req
                .file_path
                .as_deref()
                .ok_or_else(|| anyhow!("Missing file_path for video"))?;
            let bytes = tokio::fs::read(path).await?;
            let uploaded = client
                .upload(bytes, MediaType::Video, UploadOptions::default())
                .await
                .map_err(|e| anyhow!("Upload failed: {e}"))?;
            let mut vid = wa::message::VideoMessage::default();
            vid.url = Some(uploaded.url);
            vid.direct_path = Some(uploaded.direct_path);
            vid.media_key = Some(uploaded.media_key.to_vec());
            vid.file_enc_sha256 = Some(uploaded.file_enc_sha256.to_vec());
            vid.file_sha256 = Some(uploaded.file_sha256.to_vec());
            vid.file_length = Some(uploaded.file_length);
            vid.media_key_timestamp = Some(uploaded.media_key_timestamp);
            vid.streaming_sidecar = uploaded.streaming_sidecar;
            vid.mimetype = Some(
                req.mimetype
                    .clone()
                    .unwrap_or_else(|| "video/mp4".to_string()),
            );
            if req.gif_playback {
                vid.gif_playback = Some(true);
            }
            if let Some(thumb_b64) = req.jpeg_thumbnail_b64.as_deref().filter(|s| !s.is_empty()) {
                if let Ok(thumb_bytes) = base64::engine::general_purpose::STANDARD.decode(thumb_b64) {
                    vid.jpeg_thumbnail = Some(thumb_bytes);
                }
            }
            if !req.text.is_empty() {
                vid.caption = Some(req.text.clone());
            }
            if req.duration_seconds > 0 {
                vid.seconds = Some(req.duration_seconds);
            }
            if req.width > 0 {
                vid.width = Some(req.width);
            }
            if req.height > 0 {
                vid.height = Some(req.height);
            }
            if let Some(c) = ctx {
                vid.context_info = Some(c).into();
            }
            msg.video_message = Some(vid).into();
        }
        "audio" => {
            let path = req
                .file_path
                .as_deref()
                .ok_or_else(|| anyhow!("Missing file_path for audio"))?;
            let bytes = tokio::fs::read(path).await?;
            let uploaded = client
                .upload(bytes, MediaType::Audio, UploadOptions::default())
                .await
                .map_err(|e| anyhow!("Upload failed: {e}"))?;
            let mut aud = wa::message::AudioMessage::default();
            aud.url = Some(uploaded.url);
            aud.direct_path = Some(uploaded.direct_path);
            aud.media_key = Some(uploaded.media_key.to_vec());
            aud.file_enc_sha256 = Some(uploaded.file_enc_sha256.to_vec());
            aud.file_sha256 = Some(uploaded.file_sha256.to_vec());
            aud.file_length = Some(uploaded.file_length);
            aud.media_key_timestamp = Some(uploaded.media_key_timestamp);
            aud.mimetype = Some(
                req.mimetype
                    .clone()
                    .unwrap_or_else(|| "audio/ogg; codecs=opus".to_string()),
            );
            aud.ptt = Some(req.ptt);
            if req.duration_seconds > 0 {
                aud.seconds = Some(req.duration_seconds);
            }
            if let Some(c) = ctx {
                aud.context_info = Some(c).into();
            }
            msg.audio_message = Some(aud).into();
        }
        "document" => {
            let path = req
                .file_path
                .as_deref()
                .ok_or_else(|| anyhow!("Missing file_path for document"))?;
            let bytes = tokio::fs::read(path).await?;
            let uploaded = client
                .upload(bytes, MediaType::Document, UploadOptions::default())
                .await
                .map_err(|e| anyhow!("Upload failed: {e}"))?;
            let mut doc = wa::message::DocumentMessage::default();
            doc.url = Some(uploaded.url);
            doc.direct_path = Some(uploaded.direct_path);
            doc.media_key = Some(uploaded.media_key.to_vec());
            doc.file_enc_sha256 = Some(uploaded.file_enc_sha256.to_vec());
            doc.file_sha256 = Some(uploaded.file_sha256.to_vec());
            doc.file_length = Some(uploaded.file_length);
            doc.media_key_timestamp = Some(uploaded.media_key_timestamp);
            doc.mimetype = Some(
                req.mimetype
                    .clone()
                    .unwrap_or_else(|| "application/octet-stream".to_string()),
            );
            doc.file_name = req.file_name.clone();
            doc.title = req.file_name.clone();
            if !req.text.is_empty() {
                doc.caption = Some(req.text.clone());
            }
            if let Some(c) = ctx {
                doc.context_info = Some(c).into();
            }
            msg.document_message = Some(doc).into();
        }
        other => return Err(anyhow!("Unsupported send kind: {other}")),
    }

    let result = client
        .send(SendRequest::new(&to, msg))
        .await
        .map_err(|e| anyhow!("Send failed: {e}"))?;

    let now_ms = std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_millis() as i64)
        .unwrap_or(0);

    Ok(json!({
        "message_id": result.message_id.to_string(),
        "timestamp_ms": now_ms,
    }))
}

#[derive(Deserialize)]
struct MediaDownloadMeta {
    media_type: String,
    direct_path: String,
    media_key_b64: String,
    file_enc_sha256_b64: String,
    file_sha256_b64: String,
    file_length: u64,
}

async fn download_media_internal(
    account_id: &str,
    meta: MediaDownloadMeta,
    dest_path: &str,
) -> Result<()> {
    let client = get_client(account_id)?;
    let engine = base64::engine::general_purpose::STANDARD;
    let media_key = engine.decode(&meta.media_key_b64)?;
    let file_sha256 = engine.decode(&meta.file_sha256_b64)?;
    let file_enc_sha256 = engine.decode(&meta.file_enc_sha256_b64)?;
    let media_type = match meta.media_type.as_str() {
        "image" => MediaType::Image,
        "sticker" => MediaType::Sticker,
        "video" => MediaType::Video,
        "audio" => MediaType::Audio,
        _ => MediaType::Document,
    };
    let params = DownloadParams::encrypted(
        meta.direct_path,
        &media_key,
        &file_sha256,
        &file_enc_sha256,
        meta.file_length,
        media_type,
    )
    .map_err(|e| anyhow!("Invalid download params: {e}"))?;

    let bytes = client
        .download(&params, DownloadLimits::default())
        .await
        .map_err(|e| anyhow!("Download failed: {e}"))?;

    if let Some(parent) = PathBuf::from(dest_path).parent() {
        tokio::fs::create_dir_all(parent).await?;
    }
    tokio::fs::write(dest_path, bytes).await?;
    Ok(())
}

// ================================ JNI Exports ================================

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeInit(
    env: JNIEnv,
    _class: JClass,
    callback: JObject,
) -> jboolean {
    #[cfg(target_os = "android")]
    {
        android_logger::init_once(
            android_logger::Config::default()
                .with_max_level(log::LevelFilter::Info)
                .with_tag("ParaboxWaJni"),
        );
    }
    let Ok(vm) = env.get_java_vm() else {
        return 0;
    };
    let Ok(global_ref) = env.new_global_ref(callback) else {
        return 0;
    };
    let lock = CALLBACK.get_or_init(|| Mutex::new(None));
    *lock.lock().unwrap_or_else(|e| e.into_inner()) = Some(CallbackBridge {
        vm,
        callback: global_ref,
    });
    let _ = runtime();
    1
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeStartLoginQr(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    data_dir: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let dir = jstr(&mut env, data_dir);
    let res = runtime().block_on(start_account_internal(acc, dir, None));
    let out = match res {
        Ok(()) => ok_json(json!({})),
        Err(e) => err_json(e),
    };
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeStartLoginPairCode(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    data_dir: JString,
    phone_number: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let dir = jstr(&mut env, data_dir);
    let phone = jstr(&mut env, phone_number);
    let res = runtime().block_on(start_account_internal(acc, dir, Some(phone)));
    let out = match res {
        Ok(()) => ok_json(json!({})),
        Err(e) => err_json(e),
    };
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeStartSession(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    data_dir: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let dir = jstr(&mut env, data_dir);
    let res = runtime().block_on(start_account_internal(acc, dir, None));
    let out = match res {
        Ok(()) => ok_json(json!({})),
        Err(e) => err_json(e),
    };
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeStopSession(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    runtime().block_on(stop_account_internal(&acc));
    to_jstring(&mut env, &ok_json(json!({})))
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeLogout(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let out = runtime().block_on(async {
        if let Ok(client) = get_client(&acc) {
            let _ = client.logout().await;
        }
        stop_account_internal(&acc).await;
        ok_json(json!({}))
    });
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeSendMessage(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    request_json: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let raw = jstr(&mut env, request_json);
    let out = match serde_json::from_str::<SendMessagePayload>(&raw) {
        Ok(req) => match runtime().block_on(send_message_internal(&acc, req)) {
            Ok(val) => ok_json(val),
            Err(e) => err_json(e),
        },
        Err(e) => err_json(format!("Invalid send request JSON: {e}")),
    };
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeRevokeMessage(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    chat_jid: JString,
    message_id: JString,
    sender_jid: JString,
    from_me: jboolean,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let chat = jstr(&mut env, chat_jid);
    let msg_id = jstr(&mut env, message_id);
    let sender = jstr(&mut env, sender_jid);
    let is_from_me = from_me != 0;

    let out = runtime().block_on(async {
        let client = match get_client(&acc) {
            Ok(c) => c,
            Err(e) => return err_json(e),
        };
        let to = match Jid::from_str(&chat) {
            Ok(j) => j,
            Err(e) => return err_json(format!("Invalid chat JID: {e}")),
        };
        let revoke_type = if is_from_me {
            RevokeType::Sender
        } else if let Ok(s_jid) = Jid::from_str(&sender) {
            RevokeType::Admin {
                original_sender: s_jid,
            }
        } else {
            RevokeType::Sender
        };
        match client.revoke_message_raw(to, msg_id, revoke_type).await {
            Ok(_) => ok_json(json!({})),
            Err(e) => err_json(format!("Revoke failed: {e}")),
        }
    });
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeDownloadMedia(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    media_json: JString,
    dest_path: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let raw = jstr(&mut env, media_json);
    let dest = jstr(&mut env, dest_path);
    let out = match serde_json::from_str::<MediaDownloadMeta>(&raw) {
        Ok(meta) => match runtime().block_on(download_media_internal(&acc, meta, &dest)) {
            Ok(()) => ok_json(json!({})),
            Err(e) => err_json(e),
        },
        Err(e) => err_json(format!("Invalid media JSON: {e}")),
    };
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeListGroups(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let out = runtime().block_on(async {
        let client = match get_client(&acc) {
            Ok(c) => c,
            Err(e) => return err_json(e),
        };
        match client.groups().list_participating().await {
            Ok(groups) => {
                let list: Vec<Value> = groups
                    .into_iter()
                    .map(|g| {
                        json!({
                            "jid": g.id.to_string(),
                            "subject": g.subject,
                            "participants": [],
                        })
                    })
                    .collect();
                ok_json(json!({ "groups": list }))
            }
            Err(e) => err_json(format!("list_participating failed: {e}")),
        }
    });
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeGetGroupMetadata(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    group_jid: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let gjid = jstr(&mut env, group_jid);
    let out = runtime().block_on(async {
        let client = match get_client(&acc) {
            Ok(c) => c,
            Err(e) => return err_json(e),
        };
        let jid = match Jid::from_str(&gjid) {
            Ok(j) => j,
            Err(e) => return err_json(format!("Invalid group JID: {e}")),
        };
        match client.groups().fetch_metadata(&jid).await {
            Ok(meta) => {
                let participants: Vec<String> = meta
                    .participants
                    .into_iter()
                    .map(|p| p.jid.to_string())
                    .collect();
                ok_json(json!({
                    "group": {
                        "jid": meta.id.to_string(),
                        "subject": meta.subject,
                        "participants": participants,
                    }
                }))
            }
            Err(e) => err_json(format!("fetch_metadata failed: {e}")),
        }
    });
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeGetUserInfo(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    user_jid: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let ujid = jstr(&mut env, user_jid);
    let out = runtime().block_on(async {
        let client = match get_client(&acc) {
            Ok(c) => c,
            Err(e) => return err_json(e),
        };
        let jid = match Jid::from_str(&ujid) {
            Ok(j) => j,
            Err(e) => return err_json(format!("Invalid user JID: {e}")),
        };
        match client.contacts().get_user_info(&[jid.clone()]).await {
            Ok(map) => {
                let info = map.get(&jid);
                let name = info
                    .and_then(|u| u.verified_name.as_ref())
                    .and_then(|v| v.name.clone())
                    .unwrap_or_default();
                ok_json(json!({
                    "contact": {
                        "jid": jid.to_string(),
                        "name": name,
                        "push_name": "",
                        "phone": jid.user.as_str(),
                    }
                }))
            }
            Err(e) => err_json(format!("get_user_info failed: {e}")),
        }
    });
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeGetProfilePicture(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    jid_str: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let raw_jid = jstr(&mut env, jid_str);
    let out = runtime().block_on(async {
        let client = match get_client(&acc) {
            Ok(c) => c,
            Err(e) => return err_json(e),
        };
        let jid = match Jid::from_str(&raw_jid) {
            Ok(j) => j,
            Err(e) => return err_json(format!("Invalid JID: {e}")),
        };
        let target = if jid.is_group() {
            ProfilePictureTarget::Group(&jid)
        } else {
            ProfilePictureTarget::Contact(&jid)
        };
        let req = ProfilePictureRequest::new(target, ProfilePictureType::Preview);
        match client.pictures().lookup(req).await {
            Ok(lookup) => {
                let url = lookup.found().map(|p| p.url.clone()).unwrap_or_default();
                ok_json(json!({ "url": url }))
            }
            Err(e) => err_json(format!("picture lookup failed: {e}")),
        }
    });
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeIsOnWhatsApp(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    phone_number: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let phone = jstr(&mut env, phone_number);
    let out = runtime().block_on(async {
        let client = match get_client(&acc) {
            Ok(c) => c,
            Err(e) => return err_json(e),
        };
        let jid = Jid::pn(&phone);
        match client.contacts().is_on_whatsapp(&[jid]).await {
            Ok(results) => {
                let found = results
                    .into_iter()
                    .find(|r| r.is_registered)
                    .map(|r| r.jid.to_string())
                    .unwrap_or_default();
                ok_json(json!({ "jid": found }))
            }
            Err(e) => err_json(format!("is_on_whatsapp failed: {e}")),
        }
    });
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeCreateGroup(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    subject: JString,
    participants_json: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let subj = jstr(&mut env, subject);
    let p_raw = jstr(&mut env, participants_json);
    let out = runtime().block_on(async {
        let client = match get_client(&acc) {
            Ok(c) => c,
            Err(e) => return err_json(e),
        };
        let jid_strings: Vec<String> = serde_json::from_str(&p_raw).unwrap_or_default();
        let participants: Vec<GroupParticipantOptions> = jid_strings
            .iter()
            .filter_map(|s| Jid::from_str(s).ok())
            .map(GroupParticipantOptions::new)
            .collect();
        let options = GroupCreateOptions::new(subj.clone()).with_participants(participants);
        match client.groups().create_group(options).await {
            Ok(res) => ok_json(json!({
                "group": {
                    "jid": res.metadata.id.to_string(),
                    "subject": subj,
                    "participants": jid_strings,
                }
            })),
            Err(e) => err_json(format!("create_group failed: {e}")),
        }
    });
    to_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_ojhdt_parabox_extension_whatsapp_core_WaNativeBridge_nativeMarkChatRead(
    mut env: JNIEnv,
    _class: JClass,
    account_id: JString,
    chat_jid: JString,
    message_ids_json: JString,
    sender_jid: JString,
) -> jstring {
    let acc = jstr(&mut env, account_id);
    let chat = jstr(&mut env, chat_jid);
    let ids_raw = jstr(&mut env, message_ids_json);
    let sender = jstr(&mut env, sender_jid);
    let out = runtime().block_on(async {
        let client = match get_client(&acc) {
            Ok(c) => c,
            Err(e) => return err_json(e),
        };
        let chat_j = match Jid::from_str(&chat) {
            Ok(j) => j,
            Err(e) => return err_json(format!("Invalid chat JID: {e}")),
        };
        let sender_j = if sender.is_empty() {
            None
        } else {
            Jid::from_str(&sender).ok()
        };
        let ids: Vec<String> = serde_json::from_str(&ids_raw).unwrap_or_default();
        let id_refs: Vec<&str> = ids.iter().map(|s| s.as_str()).collect();
        match client.mark_as_read(&chat_j, sender_j.as_ref(), &id_refs).await {
            Ok(()) => ok_json(json!({})),
            Err(e) => err_json(format!("mark_as_read failed: {e}")),
        }
    });
    to_jstring(&mut env, &out)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn maps_plain_text_message() {
        let mut m = wa::Message::default();
        m.conversation = Some("Hello WhatsApp".to_string());
        match map_proto_message(
            "MSG1",
            "15551234567@s.whatsapp.net",
            "15551234567@s.whatsapp.net",
            "Alice",
            "",
            false,
            false,
            1700000000000,
            &m,
        ) {
            MappedPayload::Message(val) => {
                assert_eq!(val["kind"], "text");
                assert_eq!(val["text"], "Hello WhatsApp");
                assert_eq!(val["id"], "MSG1");
            }
            _ => panic!("expected message"),
        }
    }

    #[test]
    fn maps_revoke_protocol_message() {
        let mut key = wa::MessageKey::default();
        key.id = Some("TARGET_ID".to_string());
        key.remote_jid = Some("15551234567@s.whatsapp.net".to_string());
        let mut proto = wa::message::ProtocolMessage::default();
        proto.r#type = Some(wa::message::protocol_message::Type::Revoke.into());
        proto.key = Some(key).into();
        let mut m = wa::Message::default();
        m.protocol_message = Some(proto).into();

        match map_proto_message(
            "REV1",
            "15551234567@s.whatsapp.net",
            "15551234567@s.whatsapp.net",
            "Alice",
            "",
            false,
            false,
            1700000001000,
            &m,
        ) {
            MappedPayload::Revoke {
                chat_jid,
                message_id,
            } => {
                assert_eq!(chat_jid, "15551234567@s.whatsapp.net");
                assert_eq!(message_id, "TARGET_ID");
            }
            _ => panic!("expected revoke"),
        }
    }
}
