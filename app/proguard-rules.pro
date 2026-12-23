-dontwarn io.github.libxposed.annotation.**

# 保留 libxposed 模块入口，并在混淆后重写 java_init.list
-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}

# 激活状态仓库通过框架服务回调，不需要反射保留
-keep class io.github.libxposed.service.** { *; }
# Xposed entry class must match META-INF/xposed/java_init.list.
-keep class com.xixi.nocos.hook.CosaModule { *; }
-keep class com.xixi.nocos.hook.ScreenshotFixModule { *; }
-keep class com.xixi.nocos.hook.ScreenRecorderModule { *; }
-keep class com.xixi.nocos.hook.LauncherMenuModule { *; }
-keep class com.xixi.nocos.hook.ThemeVipModule { *; }
-keep class com.xixi.nocos.hook.GameStartAnimationModule { *; }
-keep class com.xixi.nocos.hook.KeyboardModule { *; }
-keep class com.xixi.nocos.hook.PermissionManagerModule { *; }
-keep class com.xixi.nocos.hook.MultiAppModule { *; }
-dontwarn io.github.libxposed.**
-keep class com.xixi.nocos.hook.StatusBarModule { *; }

-keep class com.xixi.nocos.hook.GameBrightnessModule { *; }
