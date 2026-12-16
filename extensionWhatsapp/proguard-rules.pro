# Keep WhatsApp JNI bridge and callback classes intact for libparabox_whatsapp_jni.so
-keep class com.ojhdt.parabox.extension.whatsapp.core.WaNativeBridge { *; }
-keep class com.ojhdt.parabox.extension.whatsapp.core.WaNativeCallback { *; }
-keepclassmembers class * implements com.ojhdt.parabox.extension.whatsapp.core.WaNativeCallback { *; }

# Keep Parabox Extension Service entry point
-keep class com.ojhdt.parabox.extension.whatsapp.WaExtensionService { *; }
