# Preserve JNA and UniFFI generated native bindings
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class dev.verre.mobile.ffi.** { *; }
-dontwarn java.awt.**
-dontwarn javax.swing.**
