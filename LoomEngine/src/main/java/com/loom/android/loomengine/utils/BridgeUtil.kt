package com.loom.android.loomengine.utils

import android.content.Context
import com.facebook.react.bridge.CatalystInstance
import com.facebook.react.bridge.CatalystInstanceImpl


internal object BridgeUtil {
    fun loadScriptFromAsset(
        context: Context?,
        instance: CatalystInstance?,
        assetName: String, loadSynchronously: Boolean
    ) {
        context ?: return
        instance ?: return
        var source = assetName
        if (!assetName.startsWith("assets://")) {
            source = "assets://$assetName"
        }
        (instance as CatalystInstanceImpl).loadScriptFromAssets(
            context.assets,
            source, loadSynchronously
        )
    }


    fun loadScriptFromFile(
        fileName: String?,
        instance: CatalystInstance?,
        sourceUrl: String?,
        loadSynchronously: Boolean
    ) {
        if (fileName == null) return
        if (sourceUrl == null) return
        if (instance == null) return
        try {
            (instance as CatalystInstanceImpl).loadScriptFromFile(
                fileName,
                sourceUrl,
                loadSynchronously
            )
        } catch (e: Exception) {}
    }
}