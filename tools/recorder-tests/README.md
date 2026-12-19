运行 bash tools/recorder-tests/check.sh 可检查浮窗按钮、拖动、模式动画、区域选择取消、连续录屏、停止后保留浮窗、相册跳转和运行时开关。

测试直接编译应用中的 Java 控制代码，Android 视图与系统服务由夹具替代。GitHub 发版前会运行这些测试。

运行 bash tools/recorder-tests/apk/check.sh /path/to/recorder.apk 可检查实际录屏 APK 的接口识别，需要 smali、baksmali、zip。测试会重命名接口并拆分 DEX，验证识别与类名、混淆方法名及 APK 拆包布局无关，同时验证缺失和歧义特征会拒绝接管。

这些检查无法替代目标手机上对系统录屏、相册和 Xposed 框架的验证。
