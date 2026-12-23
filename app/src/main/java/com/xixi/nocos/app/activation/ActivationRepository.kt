package com.xixi.nocos.app.activation

import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 模块激活状态。
 *
 * 现代 libxposed API 不会再把自己注入模块应用自身，因此不能靠“Hook 自己”判断。
 * 正确做法是注册 [XposedServiceHelper]，由框架在模块应用启动时通过
 * `${applicationId}.XposedService` Provider 下发 Binder。收到服务即代表框架已识别并启用了模块。
 */
sealed interface ActivationState {
    data object Checking : ActivationState

    data object Inactive : ActivationState

    data class Active(
        val frameworkName: String,
        val frameworkVersion: String,
        val apiVersion: Int,
        val scope: List<String>,
        val runningTargets: Int,
    ) : ActivationState
}

class ActivationRepository private constructor() : XposedServiceHelper.OnServiceListener {

    private val mutableState = MutableStateFlow<ActivationState>(ActivationState.Checking)
    val state: StateFlow<ActivationState> = mutableState.asStateFlow()

    @Volatile
    private var boundService: XposedService? = null

    override fun onServiceBind(service: XposedService) {
        boundService = service
        publish(service)
    }

    override fun onServiceDied(service: XposedService) {
        if (boundService === service) {
            boundService = null
        }
        mutableState.value = ActivationState.Inactive
    }

    fun remotePreferences(group: String): android.content.SharedPreferences? =
        boundService?.let { runCatching { it.getRemotePreferences(group) }.getOrNull() }

    fun refresh() {
        val service = boundService
        if (service == null) {
            mutableState.value = ActivationState.Inactive
        } else {
            publish(service)
        }
    }

    /** 首次绑定不会无限停留在“检测中”。 */
    fun finishInitialCheckIfNeeded() {
        if (mutableState.value is ActivationState.Checking) {
            mutableState.value = ActivationState.Inactive
        }
    }

    private fun publish(service: XposedService) {
        runCatching {
            ActivationState.Active(
                frameworkName = service.frameworkName.takeIf { it.isNotBlank() } ?: "LSPosed",
                frameworkVersion = service.frameworkVersion,
                apiVersion = service.apiVersion,
                scope = service.scope.orEmpty(),
                runningTargets = service.runningTargets.orEmpty().size,
            )
        }.onSuccess {
            mutableState.value = it
        }.onFailure {
            mutableState.value = ActivationState.Inactive
        }
    }

    companion object {
        val instance: ActivationRepository by lazy {
            ActivationRepository().also(XposedServiceHelper::registerListener)
        }
    }
}
