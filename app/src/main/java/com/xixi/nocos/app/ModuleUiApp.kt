package com.xixi.nocos.app

import android.app.Application
import com.xixi.nocos.app.activation.ActivationRepository

class ModuleUiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // 尽早注册，框架服务可能在 Application 创建之前就已经把 Binder 送进 Provider。
        ActivationRepository.instance
    }
}
