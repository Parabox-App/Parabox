# Android 自动发布

[Android Release 工作流](../.github/workflows/android-release.yml)监听 `v2` 的推送。只有推送所指向的提交确实由合入 `v2` 的 PR 产生，才会构建和发布。在 **Settings → Environments → release** 下配置签名 Secrets，再把工作流合入仓库。作业默认绑定 `release` 环境，也支持已有的仓库级 Secrets。

使用其他 Environment 名称时，在 **Settings → Secrets and variables → Actions → Variables** 新建仓库变量 `PARABOX_RELEASE_ENVIRONMENT`，填写该环境名称。该变量须位于仓库级，工作流用它选择环境。若环境限制部署分支，请允许 `v2`。若配置了 Required reviewers，发布作业会等待审批后运行。

| Secret | 用途 |
| --- | --- |
| `APP_KEYSTORE_BASE64`、`TDLIB_KEYSTORE_BASE64`、`WHATSAPP_KEYSTORE_BASE64` | 三个 APK 模块对应的发布密钥库文件，编码为 Base64 |
| `APP_KEYSTORE_PASSWORD`、`TDLIB_KEYSTORE_PASSWORD`、`WHATSAPP_KEYSTORE_PASSWORD` | 密钥库密码 |
| `APP_KEY_ALIAS`、`TDLIB_KEY_ALIAS`、`WHATSAPP_KEY_ALIAS` | 签名密钥别名 |
| `APP_KEY_PASSWORD`、`TDLIB_KEY_PASSWORD`、`WHATSAPP_KEY_PASSWORD` | 签名密钥密码 |
| `PLAY_UPLOAD_KEYSTORE_BASE64` | Google Play 上传密钥库文件，编码为 Base64 |
| `PLAY_UPLOAD_KEYSTORE_PASSWORD` | 上传密钥库密码 |
| `PLAY_UPLOAD_KEY_ALIAS` | 上传密钥别名 |
| `PLAY_UPLOAD_KEY_PASSWORD` | 上传密钥密码 |

已分发的 APK 应继续使用原来的签名证书，这样用户才能覆盖安装。两个模块使用同一把密钥时，可以为两个模块填写同样的 Secret 值。

在 **Settings → Environments → release → Environment variables** 中配置下表变量。使用其他环境名称时，在相应环境下配置。工作流在步骤执行时读取这些值，此时环境变量已可用。

## Environment variables

| 变量 | 默认值 | 用途 |
| --- | --- | --- |
| `PLAY_UPLOAD_CERT_SHA256` | 必填 | Play Console「应用完整性」中的上传密钥证书 SHA-256，工作流会核对 AAB 的签名者 |
| `PARABOX_RELEASE_VERSION_BASE` | `2.0.0` | 版本名的主、次、修订号。工作流追加 `-alpha.<运行编号>` |
| `PARABOX_RELEASE_VERSION_CODE_OFFSET` | `100000` | 两个模块的 `versionCode` 起点。实际值为偏移量加运行编号，应大于已发布的最高版本号 |

版本号在构建时注入。Release 标签指向 PR 合并提交，首次运行的默认版本为 `v2.0.0-alpha.1`。日常本地构建继续使用 Gradle 文件中的默认版本号。

每次发布都会上传 Parabox、TDLib 和 WhatsApp 各三份已签名 APK，分别为 `arm64-v8a`、`armeabi-v7a` 和 `all`。通用包还包含构建所支持的 x86 平台。GitHub 根据上一标签自动生成更新日志，九份 APK 和 SHA-256 校验文件齐备后才公开预发行版。同一次运行失败后可重试。

主 App 的 `Parabox-<版本>-play.aab` 使用同一次运行的版本号，目标 API 为 36，可从该次 Actions 运行的 **Artifacts** 下载。工作流校验 AAB 清单、签名和生成 APK 的 16 KB 对齐。首次上传前，在 Play Console 核对所有轨道已使用的最高 `versionCode`，必要时先调整偏移量。将 AAB 上传到 Google Play 内部测试轨道，确认签名与版本号通过校验，并在 Android 16 上验证安装和启动。
