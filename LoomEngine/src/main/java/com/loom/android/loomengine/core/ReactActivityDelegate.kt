package com.loom.android.loomengine.core

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.KeyEvent
import com.facebook.infer.annotation.Assertions
import com.facebook.react.ReactDelegate
import com.facebook.react.ReactHost
import com.facebook.react.ReactInstanceManager
import com.facebook.react.ReactNativeHost
import com.facebook.react.ReactRootView
import com.facebook.react.bridge.Callback
import com.facebook.react.defaults.DefaultReactHost.getDefaultReactHost
import com.facebook.react.modules.core.PermissionListener


internal class ReactActivityDelegate(
    val reactNativeHost: ReactNativeHost,
    activity: Activity,
    private val mainComponentName: String?,
    var launchOptions: Bundle?
) {
    private val mActivity: Activity = activity

    private var mPermissionListener: PermissionListener? = null

    private var mPermissionsCallback: Callback? = null
    private lateinit var mReactDelegate: ReactDelegate

    fun createRootView(): ReactRootView {
        return ReactRootView(context).also {
            it.setIsFabric(false)
        }
    }

    private val reactHost: ReactHost
        get() = getDefaultReactHost(mActivity.applicationContext, reactNativeHost)

    val reactInstanceManager: ReactInstanceManager
        get() = reactNativeHost.reactInstanceManager

    fun onCreate(savedInstanceState: Bundle?) {
        val mainComponentName = mainComponentName

        this.mReactDelegate = object : ReactDelegate(
            plainActivity,
            reactNativeHost, mainComponentName, launchOptions,
            false
        ) {
            override fun createRootView(): ReactRootView {
                return this@ReactActivityDelegate.createRootView()

            }
        }


        if (!this.mainComponentName.isNullOrEmpty()) {
            loadApp(mainComponentName)
        }
    }

    fun onCreateReactDelegate(savedInstanceState: Bundle?) {
        val mainComponentName = mainComponentName
        this.mReactDelegate = object : ReactDelegate(
            plainActivity,
            reactNativeHost, mainComponentName, launchOptions,
            false
        ) {
            override fun createRootView(): ReactRootView {
                return this@ReactActivityDelegate.createRootView()

            }
        }

    }

    fun loadApp(appKey: String?) {
        try {
            mReactDelegate.loadApp(appKey)
        } catch (e: IllegalStateException) {
            e.printStackTrace()
        }
        plainActivity.setContentView(mReactDelegate.reactRootView)
    }

    fun onPause() {
        mReactDelegate.onHostPause()
    }

    fun onResume() {
        mReactDelegate.onHostResume()

        if (mPermissionsCallback != null) {
            mPermissionsCallback?.invoke()
            mPermissionsCallback = null
        }
    }

    fun onDestroy() {
        mReactDelegate.onHostDestroy()
    }

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        mReactDelegate.onActivityResult(requestCode, resultCode, data, true)
    }

    fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        return this.mReactDelegate.onKeyDown(keyCode, event)
    }

    fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        return mReactDelegate.shouldShowDevMenuOrReload(keyCode, event)
    }

    fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        return mReactDelegate.onKeyLongPress(keyCode)
    }

    fun onBackPressed(): Boolean {
        return mReactDelegate.onBackPressed()
    }

    fun onNewIntent(intent: Intent?): Boolean {
        return mReactDelegate.onNewIntent(intent)
    }

    fun onWindowFocusChanged(hasFocus: Boolean) {
        if (reactNativeHost.hasInstance()) {
            reactInstanceManager.onWindowFocusChange(hasFocus)
        }
        mReactDelegate.onWindowFocusChanged(hasFocus)
    }

    fun requestPermissions(
        permissions: Array<String>, requestCode: Int, listener: PermissionListener?
    ) {
        mPermissionListener = listener
        plainActivity.requestPermissions(permissions, requestCode)
    }

    fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray?
    ) {
        mPermissionsCallback =
            Callback {
                if (mPermissionListener != null
                    && mPermissionListener?.onRequestPermissionsResult(
                        requestCode, permissions, grantResults!!
                    ) == true
                ) {
                    mPermissionListener = null
                }
            }
    }

    val context: Context
        get() = Assertions.assertNotNull(mActivity)

    val plainActivity: Activity
        get() = (context as Activity)

    fun onConfigurationChanged(newConfig: Configuration) {
        mReactDelegate.onConfigurationChanged(newConfig)
    }

}

