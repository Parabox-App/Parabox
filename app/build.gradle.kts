import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.commons.ClassRemapper
import org.objectweb.asm.commons.Remapper
import java.util.jar.JarEntry
import java.util.jar.JarFile
import java.util.jar.JarOutputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.parcelize")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.kotlinx.atomicfu")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
    id("com.google.gms.google-services")
    id("com.google.android.libraries.mapsplatform.secrets-gradle-plugin")
    id("dev.rikka.tools.refine")
}

val isPlayBundle = providers.gradleProperty("paraboxPlayBundle")
    .map(String::toBoolean)
    .getOrElse(false)

android {
    namespace = "com.ojhdtapp.parabox"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ojhdtapp.parabox"
        minSdk = 26
        //noinspection EditedTargetSdkVersion
        targetSdk = 36
        versionCode = providers.gradleProperty("paraboxReleaseVersionCode").map(String::toInt).getOrElse(17)
        versionName = providers.gradleProperty("paraboxReleaseVersionName").getOrElse("2.0.0-alpha01")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        javaCompileOptions {
            annotationProcessorOptions {
                arguments.put("room.schemaLocation", "$projectDir/schemas".toString())
                arguments.put("room.incremental", "true")
            }
        }
    }

    flavorDimensions += "distribution"

    productFlavors {
        create("standard") {
            dimension = "distribution"
            isDefault = true
            buildConfigField("boolean", "ENABLE_FOREGROUND_SERVICES", "true")
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("boolean", "ENABLE_FOREGROUND_SERVICES", "false")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    packaging {
        jniLibs {
            excludes.add("META-INF/**")
        }
        resources {
            excludes.add("META-INF/**")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "21"
    }

    buildFeatures {
        compose = true
    }

    splits {
        abi {
            isEnable = !isPlayBundle
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            isUniversalApk = isEnable
        }
    }

    lint {
        abortOnError = true
    }
}

kapt {
    correctErrorTypes = true
}

val relocateOneBotSdk by tasks.registering {
    val inputJar = layout.projectDirectory.file("libs/onebot-kotlin-sdk.jar")
    val outputJar = layout.buildDirectory.file("generated/shaded-libs/onebot-kotlin-sdk-relocated.jar")
    inputs.file(inputJar)
    outputs.file(outputJar)

    doLast {
        val src = inputJar.asFile
        val dst = outputJar.get().asFile
        dst.parentFile.mkdirs()

        val slashRelocations = listOf(
            "io/ktor/" to "parabox/onebot/shaded/io/ktor/",
            "org/slf4j/" to "parabox/onebot/shaded/org/slf4j/",
            "kotlinx/coroutines/slf4j/" to "parabox/onebot/shaded/kotlinx/coroutines/slf4j/",
        )
        val dotRelocations = listOf(
            "io.ktor." to "parabox.onebot.shaded.io.ktor.",
            "org.slf4j." to "parabox.onebot.shaded.org.slf4j.",
            "kotlinx.coroutines.slf4j." to "parabox.onebot.shaded.kotlinx.coroutines.slf4j.",
        )

        fun remapSlash(s: String): String {
            for ((from, to) in slashRelocations) {
                if (s.startsWith(from)) return to + s.substring(from.length)
            }
            return s
        }

        fun remapString(s: String): String {
            var out = s
            for ((from, to) in slashRelocations) {
                if (out.contains(from)) out = out.replace(from, to)
            }
            for ((from, to) in dotRelocations) {
                if (out.contains(from)) out = out.replace(from, to)
            }
            return out
        }

        val remapper = object : Remapper() {
            override fun map(internalName: String): String = remapSlash(internalName)
            override fun mapValue(value: Any?): Any? =
                if (value is String) remapString(value) else super.mapValue(value)
        }

        JarFile(src).use { jar ->
            JarOutputStream(dst.outputStream().buffered()).use { jos ->
                val seen = HashSet<String>()
                val entries = jar.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val name = entry.name
                    if (entry.isDirectory) continue
                    if (name.startsWith("META-INF/") && (name.endsWith(".SF") || name.endsWith(".DSA") || name.endsWith(".RSA"))) {
                        continue
                    }

                    val newName = when {
                        name.endsWith(".class") -> remapSlash(name)
                        name.startsWith("META-INF/services/") -> {
                            val svc = name.removePrefix("META-INF/services/")
                            "META-INF/services/" + remapString(svc)
                        }
                        else -> name
                    }
                    if (!seen.add(newName)) continue

                    val bytes = jar.getInputStream(entry).use { it.readBytes() }
                    val outBytes = when {
                        name.endsWith(".class") -> {
                            val cr = ClassReader(bytes)
                            val cw = ClassWriter(0)
                            cr.accept(ClassRemapper(cw, remapper), 0)
                            cw.toByteArray()
                        }
                        name.startsWith("META-INF/services/") || name.startsWith("META-INF/proguard/") -> {
                            remapString(bytes.toString(Charsets.UTF_8)).toByteArray(Charsets.UTF_8)
                        }
                        else -> bytes
                    }

                    jos.putNextEntry(JarEntry(newName))
                    jos.write(outBytes)
                    jos.closeEntry()
                }
            }
        }
    }
}

dependencies {
    implementation(files(relocateOneBotSdk))
    implementation(files("libs/imageViewer.aar"))

    // android core
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("androidx.core:core-google-shortcuts:1.1.0")
    implementation("androidx.activity:activity-compose:1.12.2")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.appcompat:appcompat-resources:1.7.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")

    // ViewModel
    val lifecycleVersion = "2.8.7"
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycleVersion")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:$lifecycleVersion")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:$lifecycleVersion")
    // ViewModel utilities for Compose
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycleVersion")
    // optional - helpers for implementing LifecycleOwner in a Service
    implementation("androidx.lifecycle:lifecycle-service:$lifecycleVersion")
    // optional - ProcessLifecycleOwner provides a lifecycle for the whole application process
    implementation("androidx.lifecycle:lifecycle-process:$lifecycleVersion")

    // kotlinx
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-protobuf:1.7.3")
    implementation("org.jetbrains.kotlinx:atomicfu:0.25.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    // compose bom
    implementation(platform("androidx.compose:compose-bom:2025.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.animation:animation-graphics")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.material3:material3:1.5.0-alpha15")
    implementation("androidx.compose.material3:material3-adaptive-navigation-suite")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.12.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // google material
    implementation("com.google.android.material:material:1.12.0")

    // Accompanist
    val accVersion = "0.32.0"
    implementation("com.google.accompanist:accompanist-permissions:$accVersion")
    implementation("com.google.accompanist:accompanist-placeholder-material3:$accVersion")

    // Adaptive + Navigation 3
    val adaptiveVersion = "1.3.0-alpha09"
    implementation("androidx.compose.material3.adaptive:adaptive:$adaptiveVersion")
    implementation("androidx.compose.material3.adaptive:adaptive-layout:$adaptiveVersion")
    implementation("androidx.compose.material3.adaptive:adaptive-navigation3:$adaptiveVersion")

    val nav3Version = "1.0.0"
    implementation("androidx.navigation3:navigation3-runtime:$nav3Version")
    implementation("androidx.navigation3:navigation3-ui:$nav3Version")
    implementation("androidx.navigationevent:navigationevent-compose:1.0.0")

    // Lottie
    val lottieVersion = "6.6.2"
    implementation("com.airbnb.android:lottie-compose:$lottieVersion")

    // LazyColumnScrollbar
    implementation("com.github.nanihadesuka:LazyColumnScrollbar:1.9.0")

    // Constraint Layout
    implementation("androidx.constraintlayout:constraintlayout-compose:1.0.1")

    // DropdownMenu
    implementation("me.saket.cascade:cascade-compose:2.3.0")
    implementation("me.saket.telephoto:zoomable-image-coil:0.6.2")

    // Coil
    val coilVersion = "2.6.0"
    implementation("io.coil-kt.coil3:coil:3.0.0-rc01")
    implementation("io.coil-kt:coil-gif:$coilVersion")
    implementation("io.coil-kt:coil-svg:$coilVersion")
    implementation("io.coil-kt:coil-video:$coilVersion")
    implementation("io.coil-kt:coil-compose:$coilVersion")

    // Media3 ExoPlayer
    val media3Version = "1.6.1"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")
    implementation("androidx.media3:media3-datasource:$media3Version")
    implementation("androidx.media3:media3-common:$media3Version")

    // FontAwesome Icon
    implementation("com.github.Gurupreet:FontAwesomeCompose:1.1.0")

    // Markdown
    val richtextVersion = "1.0.0-alpha01"
    implementation("com.halilibo.compose-richtext:richtext-ui:$richtextVersion")
    implementation("com.halilibo.compose-richtext:richtext-commonmark:$richtextVersion")

    // Swipe
    implementation("me.saket.swipe:swipe:1.3.0")

    // Paging
    val pagingVersion = "3.3.6"
    implementation("androidx.paging:paging-runtime-ktx:$pagingVersion")
    implementation("androidx.paging:paging-compose:$pagingVersion")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Window
    implementation("androidx.window:window:1.3.0")

    // Haze (progressive status bar blur)
    implementation("dev.chrisbanes.haze:haze:1.7.2")

    // hilt
    val hiltVersion = "2.56.2"
    implementation("com.google.dagger:hilt-android:$hiltVersion")
    kapt("com.google.dagger:hilt-android-compiler:$hiltVersion")
    val androidxHiltVersion = "1.2.0"
    implementation("androidx.hilt:hilt-navigation-compose:$androidxHiltVersion")
    implementation("androidx.hilt:hilt-work:$androidxHiltVersion")

    // Room
    val roomVersion = "2.7.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    implementation("androidx.room:room-paging:$roomVersion")
    testImplementation("androidx.room:room-testing:$roomVersion")

    constraints {
        implementation("com.google.crypto.tink:tink-android:1.8.0") {
            because("Removing the backup library must not downgrade Tink for the remaining consumers")
        }
    }

    // log
    runtimeOnly("com.celeral:log4j2-android:1.0.0")

    // Jackson
    val jacksonVersion = "2.17.1"
    implementation("com.fasterxml.jackson.core:jackson-databind:$jacksonVersion")
    implementation("com.fasterxml.jackson.core:jackson-annotations:$jacksonVersion")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:$jacksonVersion")

    // Ktor (aligned with firebase-ai's Ktor 3.0.3 runtime; onebot-kotlin-sdk relocates its bundled Ktor 2.x)
    val ktorVersion = "3.0.3"
    implementation("io.ktor:ktor-client-core:$ktorVersion")
    implementation("io.ktor:ktor-client-okhttp:$ktorVersion")

    // Pinyin
    implementation("com.belerweb:pinyin4j:2.5.1")

    // Play Core
    implementation("com.google.android.play:review:2.0.1")
    implementation("com.google.android.play:review-ktx:2.0.1")
    implementation("com.google.android.play:app-update:2.1.0")
    implementation("com.google.android.play:app-update-ktx:2.1.0")

    // Phone number parsing & validation (CN & international)
    implementation("com.googlecode.libphonenumber:libphonenumber:8.13.52")

    // Firestore's OkHttp transport and the extension framework share gRPC internals.
    implementation(platform("io.grpc:grpc-bom:1.68.1"))

    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:34.7.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-appcheck-playintegrity")
    implementation("com.google.firebase:firebase-ai")

    // ML Kit Language ID (Play AAB uses GMS thin client; Release APK & local debug bundle model) & On-Device Translation
    add("playImplementation", "com.google.android.gms:play-services-mlkit-language-id:17.0.0")
    add("standardImplementation", "com.google.mlkit:language-id:17.0.6")
    implementation("com.google.mlkit:translate:17.0.3")

    // Map & Location
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("com.google.maps.android:maps-compose:2.11.4")
    implementation("com.google.android.gms:play-services-maps:19.0.0")
    implementation("com.google.android.libraries.places:places:4.1.0")

    // Google Drive Api
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("com.google.api-client:google-api-client-android:1.26.0") {
        exclude(group = "org.apache.httpcomponents", module = "httpclient")
    }
    implementation("com.google.apis:google-api-services-drive:v3-rev136-1.25.0") {
        exclude(group = "org.apache.httpcomponents", module = "httpclient")
    }

    // Onedrive
    implementation("com.microsoft.identity.client:msal:4.2.0")

    // Qiniu
    implementation("com.qiniu:qiniu-java-sdk:7.12.1")

    // Tencent COS
    implementation("com.qcloud.cos:cos-android-lite-nobeacon:5.9.8")


    // Extended Gestures
    implementation("com.github.SmartToolFactory:Compose-Extended-Gestures:3.0.0")

    // Amplituda
//    implementation("com.github.lincollincol:amplituda:2.2.1")

    // Apache Commons
    implementation("commons-io:commons-io:2.15.1")

    // Chrome Custom Tab
    implementation("androidx.browser:browser:1.8.0")

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.10.0")

    // Development Kit
    implementation(project(":Parabox Development Kit"))
//    implementation("com.ojhdt:parabox-development-kit:1.0.6")

    // Refine
    compileOnly(project(":app:hidden-api"))
    implementation("dev.rikka.tools.refine:runtime:4.4.0")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:4.3")
}

secrets {
    propertiesFileName = "secrets.properties"
    defaultPropertiesFileName = "local.defaults.properties"
    ignoreList.add("keyToIgnore")
    ignoreList.add("sdk.*")
}
