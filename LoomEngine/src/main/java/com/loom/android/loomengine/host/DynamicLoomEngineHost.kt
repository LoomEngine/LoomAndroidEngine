package com.loom.android.loomengine.host

import com.facebook.react.ReactInstanceEventListener
import com.facebook.react.ReactPackage
import com.facebook.react.bridge.ReactContext
import com.facebook.react.defaults.DefaultReactNativeHost
import com.loom.android.loomengine.LoomEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

internal abstract class RecyclerLoomEngineHost(loomEngine: LoomEngine) : DefaultReactNativeHost(loomEngine.application) {

    enum class State {
        LOADING,
        READY,
        DIRTY,
        ERROR
    }

    private var _state: State = State.LOADING

    fun getState(): State = _state

    fun setState(state: State) {
        this._state = state
    }

    private var referenceCount = 0

    fun upperReferenceCount() {
        this.referenceCount = ++this.referenceCount
    }

    fun downReferenceCount() {
        if (referenceCount > 0)
            this.referenceCount = --this.referenceCount
    }

    fun getReferenceCount() = referenceCount

    fun availableRelease(): Boolean {
        return this.referenceCount == 0
    }

    override val isNewArchEnabled: Boolean = false

    override val isHermesEnabled: Boolean = true

    private val rnScope = object : CoroutineScope {
        override val coroutineContext: CoroutineContext
            get() = SupervisorJob() + Dispatchers.Main
    }

    fun prepareHost(onReady: (host: RecyclerLoomEngineHost) -> Unit) {
        reactInstanceManager.addReactInstanceEventListener(object : ReactInstanceEventListener {
            override fun onReactContextInitialized(context: ReactContext) {
                reactInstanceManager.removeReactInstanceEventListener(this)
                setState(State.READY)
                onReady(this@RecyclerLoomEngineHost)
                rnScope.cancel()
            }
        })
        rnScope.launch {
            flow { emit(reactInstanceManager.createReactContextInBackground()) }.catch { it.printStackTrace() }.collect {  }
        }
    }
}

internal class DynamicLoomEngineHost(private val loomEngine: LoomEngine) :
    RecyclerLoomEngineHost(loomEngine) {

    override fun getUseDeveloperSupport(): Boolean = false

    override fun getPackages(): MutableList<ReactPackage> {
        val packages = mutableListOf<ReactPackage>()
        if (loomEngine.packages.isNotEmpty()) {
            packages.addAll(loomEngine.packages)
        }
        return packages
    }

    override fun getJSMainModuleName(): String = loomEngine.jsMainModuleName

    override fun getBundleAssetName(): String = loomEngine.commonSource

}

internal class DevLoomEngineHost(private val loomEngine: LoomEngine) :
    RecyclerLoomEngineHost(loomEngine) {


    override fun getUseDeveloperSupport(): Boolean = true

    override fun getPackages(): MutableList<ReactPackage> {
        val packages = mutableListOf<ReactPackage>()
        if (loomEngine.packages.isNotEmpty()) {
            packages.addAll(loomEngine.packages)
        }
        return packages
    }


    override fun getJSMainModuleName(): String = "index"

    override fun getBundleAssetName(): String = "index.android.bundle"

}