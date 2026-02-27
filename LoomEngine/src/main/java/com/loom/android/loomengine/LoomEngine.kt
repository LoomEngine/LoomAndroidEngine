package com.loom.android.loomengine

import android.app.Application
import com.facebook.react.ReactNativeHost
import com.facebook.react.ReactPackage
import com.loom.android.loomengine.host.DevLoomEngineHost
import com.loom.android.loomengine.host.DynamicLoomEngineHost
import com.loom.android.loomengine.host.DynamicLoomEngineHostManager

class LoomEngine private constructor(
    val application: Application,
    val commonSource: String,
    val packages: List<ReactPackage>,
    val jsMainModuleName: String,
    private val enableEngineLog: Boolean
) {

    val initReactNativeHost: ReactNativeHost by lazy {
        DynamicLoomEngineHost(this)
    }

    private val devReactNativeHost by lazy {
        DevLoomEngineHost(this)
    }

    fun getDevLoomEngineHost(): ReactNativeHost {
        return devReactNativeHost
    }

    init {
        initReactNativeHost
        devReactNativeHost
    }

    fun initEngine() {
        DynamicLoomEngineHostManager.get().setLogEnable(enableEngineLog)
        (initReactNativeHost as DynamicLoomEngineHost).prepareHost {
            DynamicLoomEngineHostManager.get().addReadyHostToPool(it)
        }
    }


    class Builder(private val application: Application) {
        private var commonSource: String = "common.android.bundle"
        private var jsMainModuleName = ""
        private val packages = mutableListOf<ReactPackage>()
        private var enableEngineLog: Boolean = false
        private var debug: Boolean = false



        fun commonAssetsBundle(source: String): Builder {
            this.commonSource = source
            return this
        }

        fun enableEngineLog(enableEngineLog: Boolean): Builder {
            this.enableEngineLog = enableEngineLog
            return this
        }

        fun packages(packages: List<ReactPackage>): Builder {
            this.packages.clear()
            this.packages.addAll(packages)
            return this
        }


        fun build(): LoomEngine {
            return LoomEngine(
                application,
                commonSource,
                packages,
                jsMainModuleName,
                enableEngineLog
            )
        }
    }
}