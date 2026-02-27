package com.loom.android.loomengine.bundle

enum class ScriptType {
    ASSETS,
    FILE,
    NETWORK
}

data class RNBundle (
    val appName: String,
    val scriptType: ScriptType,
    val scriptSource: String,
)