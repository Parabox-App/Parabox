use base64::Engine as _;
use serde_json::{Value, json};
use whatsapp_rust::prelude::*;
use whatsapp_rust::waproto::whatsapp as wa;

/// Result of inspecting an inbound or history WhatsApp protobuf message.
pub enum MappedPayload {
    Message(Value),
    Revoke { chat_jid: String, message_id: String },
    Ignore,
}

fn b64(bytes: Option<&[u8]>) -> String {
    bytes
        .map(|b| base64::engine::general_purpose::STANDARD.encode(b))
        .unwrap_or_default()
}

fn extract_context_info(ctx: Option<&wa::ContextInfo>) -> (Vec<String>, Option<Value>, bool) {
    let Some(c) = ctx else {
        return (Vec::new(), None, false);
    };
    let mentions: Vec<String> = c.mentioned_jid.iter().cloned().collect();
    let quote = c.stanza_id.as_ref().filter(|s| !s.is_empty()).map(|sid| {
        let q_text = c
            .quoted_message
            .as_option()
            .and_then(|qm| qm.text_content())
            .unwrap_or_default()
            .to_string();
        json!({
            "stanza_id": sid,
            "participant_jid": c.participant.as_deref().unwrap_or_default(),
            "text": q_text,
        })
    });
    let is_forwarded = c.is_forwarded.unwrap_or(false) || c.forwarding_score.unwrap_or(0) > 0;
    (mentions, quote, is_forwarded)
}

fn unwrap_message<'a>(msg: &'a wa::Message) -> &'a wa::Message {
    if let Some(ephem) = msg.ephemeral_message.as_option() {
        if let Some(inner) = ephem.message.as_option() {
            return unwrap_message(inner);
        }
    }
    if let Some(vo) = msg.view_once_message.as_option() {
        if let Some(inner) = vo.message.as_option() {
            return unwrap_message(inner);
        }
    }
    if let Some(vo2) = msg.view_once_message_v2.as_option() {
        if let Some(inner) = vo2.message.as_option() {
            return unwrap_message(inner);
        }
    }
    if let Some(doc_cap) = msg.document_with_caption_message.as_option() {
        if let Some(inner) = doc_cap.message.as_option() {
            return unwrap_message(inner);
        }
    }
    msg
}

pub fn map_proto_message(
    msg_id: &str,
    chat_jid: &str,
    sender_jid: &str,
    sender_name: &str,
    chat_name: &str,
    is_group: bool,
    from_me: bool,
    timestamp_ms: i64,
    raw_msg: &wa::Message,
) -> MappedPayload {
    let msg = unwrap_message(raw_msg);

    // Handle protocol revoke message
    if let Some(proto) = msg.protocol_message.as_option() {
        if proto.r#type == Some(wa::message::protocol_message::Type::Revoke.into()) {
            if let Some(key) = proto.key.as_option() {
                if let Some(target_id) = key.id.as_deref().filter(|s| !s.is_empty()) {
                    let target_chat = key
                        .remote_jid
                        .as_deref()
                        .filter(|s| !s.is_empty())
                        .unwrap_or(chat_jid);
                    return MappedPayload::Revoke {
                        chat_jid: target_chat.to_string(),
                        message_id: target_id.to_string(),
                    };
                }
            }
        }
        return MappedPayload::Ignore;
    }

    // Ignore reaction / sender key distribution / history sync protocol notifications
    if msg.reaction_message.is_set()
        || msg.sender_key_distribution_message.is_set()
        || msg.message_context_info.is_set()
            && msg.conversation.is_none()
            && !msg.extended_text_message.is_set()
            && !msg.image_message.is_set()
            && !msg.video_message.is_set()
            && !msg.audio_message.is_set()
            && !msg.document_message.is_set()
            && !msg.sticker_message.is_set()
            && !msg.location_message.is_set()
            && !msg.contact_message.is_set()
            && !msg.poll_creation_message.is_set()
            && !msg.poll_creation_message_v3.is_set()
    {
        return MappedPayload::Ignore;
    }

    let mut kind = "unsupported";
    let mut text = String::new();
    let mut mentions: Vec<String> = Vec::new();
    let mut quote: Option<Value> = None;
    let mut is_forwarded = false;
    let mut media: Option<Value> = None;
    let mut location: Option<Value> = None;

    if let Some(conv) = msg.conversation.as_deref().filter(|s| !s.is_empty()) {
        kind = "text";
        text = conv.to_string();
    } else if let Some(ext) = msg.extended_text_message.as_option() {
        kind = "text";
        text = ext.text.as_deref().unwrap_or_default().to_string();
        let (m, q, fwd) = extract_context_info(ext.context_info.as_option());
        mentions = m;
        quote = q;
        is_forwarded = fwd;
    } else if let Some(img) = msg.image_message.as_option() {
        kind = "image";
        text = img.caption.as_deref().unwrap_or_default().to_string();
        let (m, q, fwd) = extract_context_info(img.context_info.as_option());
        mentions = m;
        quote = q;
        is_forwarded = fwd;
        media = Some(json!({
            "media_type": "image",
            "direct_path": img.direct_path.as_deref().unwrap_or_default(),
            "media_key_b64": b64(img.media_key.as_deref()),
            "file_enc_sha256_b64": b64(img.file_enc_sha256.as_deref()),
            "file_sha256_b64": b64(img.file_sha256.as_deref()),
            "file_length": img.file_length.unwrap_or(0),
            "mimetype": img.mimetype.as_deref().unwrap_or("image/jpeg"),
            "file_name": "",
            "width": img.width.unwrap_or(0),
            "height": img.height.unwrap_or(0),
            "duration_seconds": 0,
            "ptt": false,
        }));
    } else if let Some(stk) = msg.sticker_message.as_option() {
        kind = "sticker";
        let (m, q, fwd) = extract_context_info(stk.context_info.as_option());
        mentions = m;
        quote = q;
        is_forwarded = fwd;
        media = Some(json!({
            "media_type": "sticker",
            "direct_path": stk.direct_path.as_deref().unwrap_or_default(),
            "media_key_b64": b64(stk.media_key.as_deref()),
            "file_enc_sha256_b64": b64(stk.file_enc_sha256.as_deref()),
            "file_sha256_b64": b64(stk.file_sha256.as_deref()),
            "file_length": stk.file_length.unwrap_or(0),
            "mimetype": stk.mimetype.as_deref().unwrap_or("image/webp"),
            "file_name": "sticker.webp",
            "width": stk.width.unwrap_or(512),
            "height": stk.height.unwrap_or(512),
            "duration_seconds": 0,
            "ptt": false,
        }));
    } else if let Some(vid) = msg.video_message.as_option() {
        kind = "video";
        text = vid.caption.as_deref().unwrap_or_default().to_string();
        let (m, q, fwd) = extract_context_info(vid.context_info.as_option());
        mentions = m;
        quote = q;
        is_forwarded = fwd;
        media = Some(json!({
            "media_type": "video",
            "direct_path": vid.direct_path.as_deref().unwrap_or_default(),
            "media_key_b64": b64(vid.media_key.as_deref()),
            "file_enc_sha256_b64": b64(vid.file_enc_sha256.as_deref()),
            "file_sha256_b64": b64(vid.file_sha256.as_deref()),
            "file_length": vid.file_length.unwrap_or(0),
            "mimetype": vid.mimetype.as_deref().unwrap_or("video/mp4"),
            "file_name": "",
            "width": vid.width.unwrap_or(0),
            "height": vid.height.unwrap_or(0),
            "duration_seconds": vid.seconds.unwrap_or(0),
            "ptt": false,
        }));
    } else if let Some(aud) = msg.audio_message.as_option() {
        kind = "audio";
        let (m, q, fwd) = extract_context_info(aud.context_info.as_option());
        mentions = m;
        quote = q;
        is_forwarded = fwd;
        media = Some(json!({
            "media_type": "audio",
            "direct_path": aud.direct_path.as_deref().unwrap_or_default(),
            "media_key_b64": b64(aud.media_key.as_deref()),
            "file_enc_sha256_b64": b64(aud.file_enc_sha256.as_deref()),
            "file_sha256_b64": b64(aud.file_sha256.as_deref()),
            "file_length": aud.file_length.unwrap_or(0),
            "mimetype": aud.mimetype.as_deref().unwrap_or("audio/ogg; codecs=opus"),
            "file_name": "",
            "width": 0,
            "height": 0,
            "duration_seconds": aud.seconds.unwrap_or(0),
            "ptt": aud.ptt.unwrap_or(false),
        }));
    } else if let Some(doc) = msg.document_message.as_option() {
        kind = "document";
        text = doc.caption.as_deref().unwrap_or_default().to_string();
        let (m, q, fwd) = extract_context_info(doc.context_info.as_option());
        mentions = m;
        quote = q;
        is_forwarded = fwd;
        let fname = doc
            .file_name
            .as_deref()
            .or(doc.title.as_deref())
            .unwrap_or("document");
        media = Some(json!({
            "media_type": "document",
            "direct_path": doc.direct_path.as_deref().unwrap_or_default(),
            "media_key_b64": b64(doc.media_key.as_deref()),
            "file_enc_sha256_b64": b64(doc.file_enc_sha256.as_deref()),
            "file_sha256_b64": b64(doc.file_sha256.as_deref()),
            "file_length": doc.file_length.unwrap_or(0),
            "mimetype": doc.mimetype.as_deref().unwrap_or("application/octet-stream"),
            "file_name": fname,
            "width": 0,
            "height": 0,
            "duration_seconds": 0,
            "ptt": false,
        }));
    } else if let Some(loc) = msg.location_message.as_option() {
        kind = "location";
        let (m, q, fwd) = extract_context_info(loc.context_info.as_option());
        mentions = m;
        quote = q;
        is_forwarded = fwd;
        location = Some(json!({
            "latitude": loc.degrees_latitude.unwrap_or(0.0),
            "longitude": loc.degrees_longitude.unwrap_or(0.0),
            "name": loc.name.as_deref().unwrap_or_default(),
            "address": loc.address.as_deref().unwrap_or_default(),
        }));
    } else if let Some(contact) = msg.contact_message.as_option() {
        kind = "contact";
        text = format!(
            "[Contact] {}",
            contact.display_name.as_deref().unwrap_or("Unknown")
        );
    } else if let Some(poll) = msg
        .poll_creation_message
        .as_option()
        .or_else(|| msg.poll_creation_message_v3.as_option())
    {
        kind = "poll";
        let name = poll.name.as_deref().unwrap_or("Poll");
        let opts: Vec<&str> = poll
            .options
            .iter()
            .filter_map(|o| o.option_name.as_deref())
            .collect();
        text = if opts.is_empty() {
            format!("[Poll] {name}")
        } else {
            format!("[Poll] {name} ({})", opts.join(" / "))
        };
    }

    let mut obj = json!({
        "id": msg_id,
        "chat_jid": chat_jid,
        "sender_jid": sender_jid,
        "sender_name": sender_name,
        "chat_name": chat_name,
        "is_group": is_group,
        "from_me": from_me,
        "timestamp_ms": timestamp_ms,
        "kind": kind,
        "text": text,
        "mentioned_jids": mentions,
        "is_forwarded": is_forwarded,
    });
    if let Some(m) = media {
        obj["media"] = m;
    }
    if let Some(q) = quote {
        obj["quote"] = q;
    }
    if let Some(l) = location {
        obj["location"] = l;
    }

    MappedPayload::Message(obj)
}
