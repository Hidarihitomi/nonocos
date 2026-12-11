package com.xixi.nocos.hook

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.AssetManager
import android.content.res.Resources
import android.os.Handler
import android.os.Looper
import android.telephony.SubscriptionManager
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.TextView
import com.xixi.nocos.common.NetworkConfig
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Executable
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap

/**
 * 网络图标：仅显示数据卡信号、国际版网络显示规范、隐藏漫游指示标、
 * 隐藏网络活动指示标、未连接蓝牙时隐藏蓝牙图标。
 *
 * 所有开关在 SystemUI 启动时读取；修改后需要重启 SystemUI。
 */
internal class NetworkIconHooks(
    private val installHook: (Executable, XposedInterface.Hooker) -> Unit,
    private val loader: ClassLoader,
    private val flags: NetworkConfig.Flags
) {

    fun install() {
        if (!flags.any) return
        if (flags.onlyDataSim) feature("data-sim") { installDataSim() }
        if (flags.internationalDisplay) feature("international") { installInternationalDisplay() }
        if (flags.hideRoaming) feature("roaming") { installHideRoaming() }
        if (flags.hideActivity) feature("activity") { installHideActivity() }
        if (flags.hideDisconnectedBluetooth) feature("bluetooth") { installHideBluetooth() }
    }

    private fun feature(name: String, action: () -> Unit) {
        runCatching(action).onFailure {
            Log.w(TAG, "Network icon feature '$name' unavailable; stock behavior retained", it)
        }
    }

    private fun hook(executable: Executable, action: (XposedInterface.Chain) -> Any?) {
        executable.isAccessible = true
        installHook(executable, XposedInterface.Hooker { chain -> action(chain) })
    }

    // ---------------------------------------------------------------- 数据卡

    private fun installDataSim() {
        val controller = Host.load(CONTROLLER_CLASS, loader)
            ?: error("StatusBarIconControllerImpl not found")
        val update = Host.method(controller, "setNewMobileIconSubIds", List::class.java)
            ?: error("setNewMobileIconSubIds not found")
        val contextField = Host.field(controller, "mContext")
            ?: error("mContext not found")

        val filter = DataSimFilter(update, contextField)
        hook(update) { chain ->
            val target = chain.thisObject ?: return@hook chain.proceed()
            val raw = chain.getArg(0) as? List<*> ?: return@hook chain.proceed()
            val ids = raw.mapNotNull { (it as? Number)?.toInt() }
            if (ids.size < 2) return@hook chain.proceed()

            val selected = DataSimRules.select(ids, dataSubId())
            filter.remember(target, ids, selected)
            (Host.getField(target, contextField) as? Context)?.let { filter.attach(it.applicationContext) }
            chain.proceed(arrayOf<Any?>(ArrayList(selected)))
        }

        // 独立信号布局不会把双卡堆叠在一起，只保留数据卡。
        val stack = Host.load(
            "com.android.systemui.statusbar.pipeline.mobile.ui.viewmodel.MobileIconsViewModel\$isStackable\$1",
            loader
        )
        Host.method(stack, "invokeSuspend", Any::class.java)?.let { method ->
            hook(method) { chain ->
                val result = chain.proceed()
                if (dataSubId() >= 0) false else result
            }
        }
        Log.i(TAG, "Data-SIM status-bar filter installed")
    }

    private fun dataSubId(): Int =
        runCatching { SubscriptionManager.getDefaultDataSubscriptionId() }.getOrDefault(-1)

    private object DataSimRules {
        fun select(ids: List<Int>, dataSubId: Int): List<Int> =
            if (ids.size > 1 && dataSubId >= 0 && dataSubId in ids) listOf(dataSubId) else ids
    }

    private class DataSimFilter(
        private val update: Method,
        private val contextField: Field
    ) {
        private data class Entry(val source: List<Int>, val rendered: List<Int>)

        private val controllers = WeakHashMap<Any, Entry>()
        private val main = Handler(Looper.getMainLooper())
        private var context: Context? = null

        private val refresh = Runnable {
            val snapshots = synchronized(controllers) {
                controllers.entries.map { it.key to it.value }
            }
            val dataSubId = runCatching {
                SubscriptionManager.getDefaultDataSubscriptionId()
            }.getOrDefault(-1)
            snapshots.forEach { (target, entry) ->
                val selected = DataSimRules.select(entry.source, dataSubId)
                if (selected != entry.rendered) {
                    runCatching {
                        update.invoke(target, ArrayList(entry.source))
                    }.onFailure {
                        Log.w(TAG, "Could not refresh data-SIM icon", it)
                    }
                }
            }
        }

        private val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == ACTION_DATA_SUBSCRIPTION_CHANGED) {
                    main.removeCallbacks(refresh)
                    main.post(refresh)
                }
            }
        }

        fun remember(target: Any, source: List<Int>, rendered: List<Int>) {
            synchronized(controllers) {
                controllers[target] = Entry(source.toList(), rendered.toList())
            }
        }

        fun attach(ctx: Context) {
            if (context != null) return
            runCatching {
                ctx.registerReceiver(
                    receiver,
                    IntentFilter(ACTION_DATA_SUBSCRIPTION_CHANGED),
                    Context.RECEIVER_EXPORTED
                )
                context = ctx
            }.onFailure {
                Log.w(TAG, "Data-SIM change listener unavailable", it)
            }
        }
    }

    // ------------------------------------------------------------ 国际版规范

    private fun installInternationalDisplay() {
        val targetIds = WeakHashMap<AssetManager, Int>()
        val methods = Resources::class.java.declaredMethods.filter { method ->
            method.name == "getBoolean" &&
                method.parameterTypes.size == 1 &&
                method.parameterTypes[0] == Integer.TYPE &&
                method.returnType == java.lang.Boolean.TYPE
        }
        methods.forEach { method ->
            hook(method) { chain ->
                val resourceId = chain.getArg(0) as? Int ?: return@hook chain.proceed()
                if (resourceId == 0) return@hook chain.proceed()
                val resources = chain.thisObject as? Resources ?: return@hook chain.proceed()
                val targetId = synchronized(targetIds) {
                    targetIds.getOrPut(resources.assets) {
                        runCatching {
                            resources.getIdentifier(
                                ALWAYS_SHOW_DATA_RAT_ICON_RESOURCE,
                                "bool",
                                SYSTEM_UI_PACKAGE
                            )
                        }.getOrDefault(0)
                    }
                }
                if (targetId != 0 && resourceId == targetId) false else chain.proceed()
            }
        }
        Log.i(TAG, "International network display installed (${methods.size} hooks)")
    }

    // ---------------------------------------------------------------- 漫游

    private fun installHideRoaming() {
        Host.methods(TextView::class.java) {
            it.name == "onDraw" && it.parameterTypes.size == 1 && it.returnType == Void.TYPE
        }.forEach { method ->
            hook(method) { chain ->
                val view = chain.thisObject as? TextView
                if (view != null && (view.id == ROAMING_TEXT_VIEW_ID || view.id == ROAMING_SPACE_VIEW_ID)) {
                    view.visibility = View.GONE
                    view.alpha = 0f
                    runCatching {
                        view.rootView.findViewById<View>(ROAMING_SPACE_VIEW_ID)
                    }.getOrNull()?.let {
                        it.visibility = View.GONE
                        it.alpha = 0f
                    }
                    return@hook null
                }
                chain.proceed()
            }
        }

        val stacked = Host.load(STACKED_VIEW_MODEL_CLASS, loader)
        Host.methods(stacked) {
            it.name == "getRoaming" && it.parameterTypes.isEmpty() &&
                it.returnType == java.lang.Boolean.TYPE
        }.forEach { method ->
            hook(method) { false }
        }

        val binding = Host.load(OS17_BINDING_CLASS, loader)
        val roamingText = Host.field(binding, "mobileRoamingText")
        val roamingSpace = Host.method(binding, "getRoamingSpace")
        Host.methods(binding) {
            it.name == "bindRoamingText" &&
                it.parameterTypes.contentEquals(arrayOf(java.lang.Boolean.TYPE))
        }.forEach { method ->
            hook(method) { chain ->
                val result = chain.proceed(arrayOf<Any?>(false))
                val owner = chain.thisObject
                (Host.getField(owner, roamingText) as? View)?.let {
                    it.visibility = View.GONE
                    it.alpha = 0f
                }
                (Host.call(owner, roamingSpace) as? View)?.let {
                    it.visibility = View.GONE
                    it.alpha = 0f
                }
                result
            }
        }

        val legacy = Host.load(LEGACY_OS16_BINDING_CLASS, loader)
        Host.methods(legacy) {
            it.name == "bindRoamingIcon" &&
                it.parameterTypes.contentEquals(arrayOf(Integer.TYPE))
        }.forEach { method ->
            hook(method) { chain -> chain.proceed(arrayOf<Any?>(0)) }
        }

        val bigType = Host.load(BIG_TYPE_BINDING_CLASS, loader)
        Host.methods(bigType) {
            it.name == "bindCustEx\$updateMobileRoaming" &&
                it.parameterTypes.lastOrNull() == Integer.TYPE
        }.forEach { method ->
            hook(method) { chain ->
                val args = chain.getArgs().toMutableList()
                if (args.isNotEmpty()) args[args.lastIndex] = 0
                val result = chain.proceed(args.toTypedArray())
                args.filterIsInstance<View>().forEach { it.visibility = View.GONE }
                result
            }
        }
        Log.i(TAG, "Mobile roaming indicator hidden")
    }

    // ------------------------------------------------------------ 网络活动

    private fun installHideActivity() {
        val binding = Host.load(MOBILE_BINDING_CLASS, loader)
        val getDataActivity = Host.method(binding, "getDataActivity")
        Host.methods(binding) {
            it.name == "updateDataActivity" &&
                it.parameterTypes.contentEquals(arrayOf(Integer.TYPE))
        }.forEach { method ->
            hook(method) { chain ->
                val result = chain.proceed(arrayOf<Any?>(0))
                (Host.call(chain.thisObject, getDataActivity) as? View)?.let {
                    it.visibility = View.GONE
                    it.alpha = 0f
                }
                result
            }
        }

        val stacked = Host.load(OPLUS_STACKED_VIEW_MODEL_CLASS, loader)
        Host.methods(stacked) {
            it.parameterTypes.isEmpty() &&
                (it.name == "getActivityContainerVisible" ||
                    it.name == "getActivityIndicatorIconResId")
        }.forEach { method ->
            hook(method) {
                if (method.returnType == java.lang.Boolean.TYPE) false else 0
            }
        }

        arrayOf(WIFI_VIEW_BINDER_CLASS, OPLUS_WIFI_SIGNAL_CLASS).forEach { className ->
            val binder = Host.load(className, loader) ?: return@forEach
            Host.methods(binder) {
                (it.name == "bind" || it.name == "bindEx") &&
                    it.parameterTypes.firstOrNull()?.let { cls ->
                        View::class.java.isAssignableFrom(cls)
                    } == true
            }.forEach { method ->
                hook(method) { chain ->
                    val result = chain.proceed()
                    (chain.getArg(0) as? View)?.let { guardWifiActivity(it) }
                    result
                }
            }
        }
        Log.i(TAG, "Network activity indicators hidden")
    }

    private class WifiGuard(
        val layout: View.OnLayoutChangeListener,
        val drawing: ViewTreeObserver.OnPreDrawListener,
        val observer: ViewTreeObserver
    )

    private val guardedWifiRoots = Collections.synchronizedMap(WeakHashMap<View, WifiGuard>())

    private fun guardWifiActivity(root: View): Boolean {
        synchronized(guardedWifiRoots) {
            if (guardedWifiRoots.containsKey(root)) return true
        }
        val targets = WifiActivityIndicatorRules.targets(
            root = root,
            children = { view ->
                if (view is ViewGroup) (0 until view.childCount).map { view.getChildAt(it) }
                else emptyList()
            },
            role = { view ->
                runCatching {
                    val resources = view.resources
                    WifiActivityIndicatorRules.role(
                        resourcePackage = resources.getResourcePackageName(view.id),
                        resourceType = resources.getResourceTypeName(view.id),
                        resourceName = resources.getResourceEntryName(view.id),
                        isImageView = view is android.widget.ImageView,
                        isViewGroup = view is ViewGroup
                    )
                }.getOrDefault(WifiActivityIndicatorRules.Role.OTHER)
            }
        )
        if (targets.isEmpty()) return false

        fun hideActivityViews() {
            targets.forEach { view ->
                if (view.visibility != View.GONE) view.visibility = View.GONE
            }
        }

        hideActivityViews()
        val layout = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            hideActivityViews()
        }
        val drawing = ViewTreeObserver.OnPreDrawListener {
            hideActivityViews()
            true
        }
        val observer = root.viewTreeObserver
        guardedWifiRoots[root] = WifiGuard(layout, drawing, observer)
        root.addOnLayoutChangeListener(layout)
        observer.addOnPreDrawListener(drawing)
        return true
    }

    // ---------------------------------------------------------------- 蓝牙

    private fun installHideBluetooth() {
        val policy = Host.load(POLICY_CLASS, loader) ?: error("Bluetooth policy not found")
        val updates = Host.methods(policy) {
            it.name.startsWith("updateBluetooth") && it.parameterCount == 0 &&
                it.returnType == Void.TYPE
        }
        require(updates.isNotEmpty()) { "Bluetooth icon update is unavailable" }
        val connected = Host.field(policy, "bluetoothConnected")
            ?: error("bluetoothConnected not found")
        val slot = Host.field(policy, "slotBluetooth") ?: error("slotBluetooth not found")
        val controller = Host.field(policy, "statusBarIconController")
            ?: error("statusBarIconController not found")
        val controllerClass = Host.load(CONTROLLER_CLASS, loader)
            ?: error("StatusBarIconControllerImpl not found")
        val visibility = Host.method(
            controllerClass,
            "setIconVisibility",
            String::class.java,
            java.lang.Boolean.TYPE
        ) ?: error("setIconVisibility not found")

        updates.forEach { update ->
            hook(update) { chain ->
                val result = chain.proceed()
                val owner = chain.thisObject ?: return@hook result
                runCatching {
                    val isConnected = connected.getBoolean(owner)
                    if (!isConnected) {
                        visibility.invoke(controller.get(owner), slot.get(owner), false)
                    }
                }.onFailure {
                    Log.w(TAG, "Unable to apply Bluetooth icon visibility", it)
                }
                result
            }
        }
        Log.i(TAG, "Disconnected Bluetooth icon hidden")
    }

    companion object {
        private const val TAG = "Eta-NetworkIcons"
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
        private const val ALWAYS_SHOW_DATA_RAT_ICON_RESOURCE = "always_show_data_rat_icon_bool"
        private const val ACTION_DATA_SUBSCRIPTION_CHANGED =
            "android.intent.action.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED"

        private const val CONTROLLER_CLASS =
            "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl"
        private const val POLICY_CLASS =
            "com.oplus.systemui.statusbar.phone.OplusPhoneStatusBarPolicyExImpl"
        private const val MOBILE_BINDING_CLASS =
            "com.oplus.systemui.statusbar.pipeline.mobile.ui.view.AbstractOplusStatusBarMobileViewBinder\$Binding"
        private const val OS17_BINDING_CLASS =
            "com.oplus.systemui.statusbar.pipeline.mobile.ui.view.OplusStatusBarMobileViewBinder\$Os17Binding"
        private const val LEGACY_OS16_BINDING_CLASS =
            "com.oplus.systemui.statusbar.pipeline.mobile.ui.view.LegacyOplusStatusBarMobileViewBinder\$Os16Binding"
        private const val BIG_TYPE_BINDING_CLASS =
            "com.oplus.systemui.statusbar.pipeline.mobile.ui.view.BigTypeStatusBarMobileViewBinderLegacy"
        private const val STACKED_VIEW_MODEL_CLASS =
            "com.android.systemui.statusbar.pipeline.mobile.ui.viewmodel.StackedMobileIconViewModelImpl"
        private const val OPLUS_STACKED_VIEW_MODEL_CLASS =
            "com.oplus.systemui.statusbar.pipeline.ui.viewmodel.OplusStackedMobileIconViewModelImpl"
        private const val WIFI_VIEW_BINDER_CLASS =
            "com.android.systemui.statusbar.pipeline.wifi.ui.binder.WifiViewBinder"
        private const val OPLUS_WIFI_SIGNAL_CLASS =
            "com.oplus.systemui.statusbar.pipeline.OplusWifiSignalExImpl"

        private const val ROAMING_SPACE_VIEW_ID = 0x7f0a0889
        private const val ROAMING_TEXT_VIEW_ID = 0x7f0a088a
    }
}
