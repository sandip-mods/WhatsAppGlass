# The module is entered through reflection: Vector/LSPosed instantiates Main from
# META-INF/xposed/java_init.list, and Settings writes GlassParams fields by reference.
-keep class io.github.sandip_mods.whatsappglass.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# libxposed API is provided at runtime (compileOnly).
-dontwarn io.github.libxposed.**
