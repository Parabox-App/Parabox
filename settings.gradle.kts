pluginManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        gradlePluginPortal()
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.google.dagger.hilt.android") {
                useModule("com.google.dagger:hilt-android-gradle-plugin:${requested.version}")
            }
        }
    }
    plugins {
        kotlin("jvm") version "2.1.21"
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        maven("https://jitpack.io")
        maven("https://s01.oss.sonatype.org/content/repositories/snapshots/")
        maven("https://pkgs.dev.azure.com/MicrosoftDeviceSDK/DuoSDK-Public/_packaging/Duo-SDK-Feed/maven/v1")
        maven("https://maven.nova-committee.cn/releases")
    }
}

rootProject.name = "Parabox"
include(":app")
include(":parabox-protocol")
include(":Parabox Development Kit")
include(":parabox-extension-ui")
include(":app:hidden-api")
include(":extensionDemo")
include(":extensionTdlib")
if (file("extensionQq").exists()) {
    include(":extensionQq")
}
if (file("extensionWechat").exists()) {
    include(":extensionWechat")
}
if (file("extensionWhatsapp").exists()) {
    include(":extensionWhatsapp")
}