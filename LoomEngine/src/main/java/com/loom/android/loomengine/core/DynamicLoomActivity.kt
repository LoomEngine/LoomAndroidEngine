package com.loom.android.loomengine.core

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.KeyEvent
import androidx.appcompat.app.AppCompatActivity
import com.facebook.react.ReactInstanceEventListener
import com.facebook.react.ReactInstanceManager
import com.facebook.react.ReactNativeHost
import com.facebook.react.bridge.ReactContext
import com.facebook.react.modules.core.DefaultHardwareBackBtnHandler
import com.facebook.react.modules.core.PermissionAwareActivity
import com.facebook.react.modules.core.PermissionListener
import com.loom.android.loomengine.LoomEngine
import com.loom.android.loomengine.bundle.RNBundle
import com.loom.android.loomengine.bundle.ScriptType
import com.loom.android.loomengine.host.DynamicLoomEngineHostManager
import com.loom.android.loomengine.host.RecyclerLoomEngineHost
import com.loom.android.loomengine.utils.ScriptLoadUtil
import com.loom.android.loomengine.utils.ScriptLoadUtil.setJsBundleAssetPath
import java.io.File


abstract class DynamicLoomActivity : AppCompatActivity(), DefaultHardwareBackBtnHandler,
    PermissionAwareActivity {

    private var mDelegate: ReactActivityDelegate? = null

    private var bundleLoaded = false

    private val usefullyHost by lazy {
        if (isDebugger()) {
            getLoomEngine().getDevLoomEngineHost() as RecyclerLoomEngineHost
        } else {
            DynamicLoomEngineHostManager.get().pullReadyHost(getLoomEngine(), getRNBundle().scriptSource)
        }
    }

    private fun createReactActivityDelegate(): ReactActivityDelegate =
        ReactActivityDelegate(
            usefullyHost,
            this,
            getMainComponentNameInner(),
            getLaunchOptions()
        )

    abstract fun getRNBundle(): RNBundle

    abstract fun getLoomEngine(): LoomEngine

    abstract fun getLaunchOptions(): Bundle?

    abstract fun isDebugger(): Boolean



    private fun getMainComponentNameInner(): String? = getRNBundle().let {
        if (!bundleLoaded && it.scriptType == ScriptType.NETWORK) {
            null
        } else {
            it.appName
        }
    }

    open fun showFrameworkLoading() = Unit

    open fun hiddenFrameworkLoading() = Unit

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isDebugger()) {
            val devEngine = (getLoomEngine().getDevLoomEngineHost() as RecyclerLoomEngineHost)
            if (devEngine.getState() != RecyclerLoomEngineHost.State.READY) {
                devEngine.prepareHost {
                    mDelegate = createReactActivityDelegate()
                    renderReactApp(savedInstanceState)
                }
            }
            mDelegate = createReactActivityDelegate()
            renderReactApp(savedInstanceState)
        } else {
            mDelegate = createReactActivityDelegate()
            renderReactApp(savedInstanceState)
        }
    }


    private fun renderReactApp(savedInstanceState: Bundle?) {

        val manager = usefullyHost.reactInstanceManager

        if (isDebugger()) {
            initView()
        } else {
            mDelegate?.onCreateReactDelegate(savedInstanceState)
        }
        showFrameworkLoading()

        val prepare =
            !manager.hasStartedCreatingInitialContext() || ScriptLoadUtil.getCatalystInstance(
                usefullyHost
            ) == null
        if (prepare) {
            manager.addReactInstanceEventListener(object : ReactInstanceEventListener {
                override fun onReactContextInitialized(context: ReactContext) {
                    if (isDebugger()) {
                        usefullyHost.reactInstanceManager.devSupportManager.onNewReactContextCreated(context)
                    }
                    loadScript { success, scriptPath ->
                        bundleLoaded = true
                        if (success)
                            runApp(scriptPath)
                    }
                    manager.removeReactInstanceEventListener(this)
                }
            })
            manager.createReactContextInBackground()
        } else {
            loadScript { success, scriptPath ->
                bundleLoaded = true
                if (success)
                    runApp(scriptPath)
            }
        }
    }

    private fun runApp(scriptPath: String?) {
        val path = if (scriptPath == null) null else "file://" + scriptPath.substring(
            0,
            scriptPath.lastIndexOf(File.separator) + 1
        )
        val bundle = getRNBundle()
        val reactInstanceManager = usefullyHost.reactInstanceManager

        val reactContext = reactInstanceManager.currentReactContext ?: return
        if (bundle.scriptType === ScriptType.NETWORK) { //如果是网络加载的话，此时正在子线程
            runOnUiThread {
                setJsBundleAssetPath(
                    reactContext,
                    path
                )
                loadApp(getMainComponentNameInner())
            }
        } else { //主线程运行

            setJsBundleAssetPath(
                reactContext,
                path
            )
            loadApp(getMainComponentNameInner())
        }
    }

    private fun loadScript(action: (success: Boolean, scriptPath: String?) -> Unit) {
        val bundle = getRNBundle()
        if (isDebugger()) {
            action.invoke(true, null)
            return
        }
        val scriptType = bundle.scriptType
        val scriptSource = bundle.scriptSource
        val instance = ScriptLoadUtil.getCatalystInstance(
            usefullyHost
        )
        when (scriptType) {
            ScriptType.ASSETS -> {
                ScriptLoadUtil.loadScriptFromAsset(
                    getRNBundle().appName,
                    applicationContext,
                    instance,
                    scriptSource,
                    false
                )
                action.invoke(true, null)
            }

            ScriptType.FILE -> {
                val scriptFile =
                    File(applicationContext.filesDir.path + File.separator + scriptSource)
                val scriptPath = scriptFile.absolutePath
                ScriptLoadUtil.loadScriptFromFile(
                    getRNBundle().appName, scriptPath, instance, scriptPath, false
                )
                action.invoke(true, scriptPath)
            }

            else -> {
                action.invoke(false, null)
            }
        }
    }

    protected fun initView() {
        mDelegate?.onCreate(null)
    }

    override fun onResume() {
        super.onResume()
        mDelegate?.onResume()

    }

    override fun onPause() {
        super.onPause()

        mDelegate?.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isDebugger()) {
            DynamicLoomEngineHostManager.get().releaseHost(usefullyHost, getLoomEngine(), getRNBundle().scriptSource)
        }
        mDelegate?.onDestroy()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        mDelegate?.onActivityResult(requestCode, resultCode, data)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        return mDelegate?.onKeyUp(keyCode, event) ?: false || super.onKeyUp(keyCode, event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        return mDelegate?.onKeyDown(keyCode, event) ?: false || super.onKeyDown(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        return mDelegate?.onKeyLongPress(keyCode, event) ?: false || super.onKeyLongPress(keyCode, event)
    }

    override fun onBackPressed() {
        if (mDelegate?.onBackPressed() != true) {
            super.onBackPressed()
        }
    }

    override fun invokeDefaultOnBackPressed() {
        super.onBackPressed()
    }

    override fun onNewIntent(intent: Intent) {
        if (mDelegate?.onNewIntent(intent) != true) {
            super.onNewIntent(intent)
        }
    }

    override fun requestPermissions(
        permissions: Array<String>,
        requestCode: Int,
        listener: PermissionListener?
    ) {
        mDelegate?.requestPermissions(permissions, requestCode, listener)
    }

    @SuppressLint("MissingSuperCall")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        mDelegate?.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    private fun getReactNativeHost(): ReactNativeHost? {
        return mDelegate?.reactNativeHost
    }

    fun getReactInstanceManager(): ReactInstanceManager? {
        return mDelegate?.reactInstanceManager
    }

    private fun loadApp(appKey: String?) {
        mDelegate?.loadApp(appKey)
        hiddenFrameworkLoading()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        mDelegate?.onConfigurationChanged(newConfig)
    }
}