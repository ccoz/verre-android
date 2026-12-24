# Preserve JNA and UniFFI generated native bindings
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class dev.verre.mobile.ffi.** { *; }
-dontwarn java.awt.**
-dontwarn javax.swing.**

# Preserve Android foreground service & Material 3 PullToRefresh internals under R8
-keep class dev.verre.mobile.service.** { *; }
-keep class androidx.compose.material3.pulltorefresh.** { *; }

# Compile-only annotations referenced by Tink (androidx.security:security-crypto)
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
