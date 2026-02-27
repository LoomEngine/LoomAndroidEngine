package com.loom.android.loomengine.utils

import android.content.Context
import com.facebook.react.ReactNativeHost
import com.facebook.react.bridge.BridgeReactContext
import com.facebook.react.bridge.CatalystInstance
import com.facebook.react.bridge.ReactContext


internal object ScriptLoadUtil {


    fun getCatalystInstance(host: ReactNativeHost?): CatalystInstance? {
        if (host == null) return null
        val manager = host.reactInstanceManager ?: return null

        val context = manager.currentReactContext ?: return null
        return context.catalystInstance
    }

    fun setJsBundleAssetPath(reactContext: ReactContext, bundleAssetPath: String?) {
        bundleAssetPath ?: return
        reactContext
            .getJSModule(BridgeReactContext.RCTDeviceEventEmitter::class.java)
            .emit("sm-bundle-changed", bundleAssetPath)
    }

    fun loadScriptFromAsset(
        appName: String?,
        context: Context?,
        instance: CatalystInstance?,
        assetName: String, isSync: Boolean
    ) {
        BridgeUtil.loadScriptFromAsset(context, instance, assetName, isSync)
    }

    fun loadScriptFromFile(
        appName: String?,
        fileName: String?,
        instance: CatalystInstance?,
        sourceUrl: String, isSync: Boolean
    ) {
        BridgeUtil.loadScriptFromFile(fileName, instance, sourceUrl, isSync)
    }

}