-keep class com.tebaldi.coincalc.** { *; }
-dontwarn kotlinx.coroutines.**

# The platform bridge is registered by its exported JNI names.
-keep class com.tebaldi.coincalc.service.NativeCore {
    native <methods>;
}
