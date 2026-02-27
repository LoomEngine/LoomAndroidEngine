package com.loom.android.loomengine.host

import android.util.Log
import com.loom.android.loomengine.LoomEngine
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue

internal class DynamicLoomEngineHostManager {
    companion object {
        private var instance: DynamicLoomEngineHostManager? = null
        fun get(): DynamicLoomEngineHostManager {
            return instance ?: synchronized(this) {
                instance ?: DynamicLoomEngineHostManager().also {
                    instance = it
                }
            }
        }

        private val TAG = DynamicLoomEngineHostManager::class.java.simpleName
    }

    private val hostPool: ConcurrentLinkedQueue<RecyclerLoomEngineHost> = ConcurrentLinkedQueue()

    private val dirtyCache: ConcurrentHashMap<String, RecyclerLoomEngineHost> = ConcurrentHashMap()

    private var logEnable = false

    fun setLogEnable(logEnable: Boolean) {
        this.logEnable = logEnable
    }

    fun addReadyHostToPool(host: RecyclerLoomEngineHost) {
        if (host.getState() != RecyclerLoomEngineHost.State.READY) {
            throw IllegalStateException("host state error: ${host.getState()}")
        }
        hostPool.offer(host)
        if (logEnable) {
            Log.d(TAG, "offer: ${host.hashCode()}")
        }
    }

    fun pullReadyHost(loomEngine: LoomEngine, cacheKey: String): RecyclerLoomEngineHost{
        if (dirtyCache.containsKey(cacheKey)) {
            val cacheHost = dirtyCache[cacheKey]
            if (cacheHost != null) {
                if (logEnable) {
                    Log.d(TAG, "pull host by cache pool: ${cacheHost.hashCode()}")
                }
                // count ++
                cacheHost.upperReferenceCount()
                return cacheHost
            }
        }
        if (hostPool.isEmpty()) {
            return DynamicLoomEngineHost(loomEngine).also {
                it.prepareHost {  }
                it.setState(RecyclerLoomEngineHost.State.DIRTY)
                it.upperReferenceCount()
                if (!dirtyCache.containsKey(cacheKey))
                    dirtyCache[cacheKey] = it
                if (logEnable) {
                    Log.d(TAG, "pull without pool: ${it.hashCode()}")
                }
            }
        }
        val available = hostPool.filter { it.getState() == RecyclerLoomEngineHost.State.READY }
        if (available.isEmpty()) {
            return DynamicLoomEngineHost(loomEngine).also {
                it.prepareHost {  }
                it.setState(RecyclerLoomEngineHost.State.DIRTY)
                it.upperReferenceCount()
                if (!dirtyCache.containsKey(cacheKey))
                    dirtyCache[cacheKey] = it
                if (logEnable) {
                    Log.d(TAG, "pull without pool, poll no ready 1: ${it.hashCode()}")
                }
            }
        }
        val usefully = try {
            val temp = available.first()
            hostPool.remove(temp)
            prepareNext(loomEngine)
            temp
        } catch (e: NoSuchElementException) {
            null
        }
        if (usefully == null) {
            return DynamicLoomEngineHost(loomEngine).also {
                it.prepareHost {  }
                it.setState(RecyclerLoomEngineHost.State.DIRTY)
                it.upperReferenceCount()
                if (!dirtyCache.containsKey(cacheKey))
                    dirtyCache[cacheKey] = it
                if (logEnable) {
                    Log.d(TAG, "pull without pool, poll no ready 2: ${it.hashCode()}")
                }
            }
        }
        usefully.setState(RecyclerLoomEngineHost.State.DIRTY)
        usefully.upperReferenceCount()
        if (!dirtyCache.containsKey(cacheKey))
            dirtyCache[cacheKey] = usefully
        if (logEnable) {
            Log.d(TAG, "pull success: ${usefully.hashCode()}")
        }
        return usefully
    }

    fun releaseHost(host: RecyclerLoomEngineHost, loomEngine: LoomEngine, cacheKey: String) {
        // count --

        if (logEnable) {
            Log.d(TAG, "start release host: ${host.hashCode()}")
        }
        if (dirtyCache.containsKey(cacheKey)) {
            dirtyCache[cacheKey]?.downReferenceCount()
            if (dirtyCache[cacheKey]?.availableRelease() == true) {
                dirtyCache.remove(cacheKey)
                host.clear()
                hostPool.remove(host)
                if (logEnable) {
                    Log.d(TAG, "release host: ${host.hashCode()}")
                }
            } else {
                if (logEnable) {
                    Log.d(TAG, "reference count down: ${host.hashCode()}, reference count: ${host.getReferenceCount()}")
                }
            }
        } else {
            host.clear()
            hostPool.remove(host)
            if (logEnable) {
                Log.d(TAG, "release host: ${host.hashCode()}")
            }
        }
        if (hostPool.isEmpty()) {
            if (logEnable) {
                Log.d(TAG, "totalSize: ${hostPool.size}")
            }
            prepareNext(loomEngine)
        } else {
            val available = hostPool.filter { it.getState() == RecyclerLoomEngineHost.State.READY }
            if (logEnable) {
                Log.d(TAG, "availableSize: ${available.size}, totalSize: ${hostPool.size}")
            }
            if (available.isEmpty()) {
                prepareNext(loomEngine)
            }
        }
    }

    private fun prepareNext(loomEngine: LoomEngine) {
        DynamicLoomEngineHost(loomEngine).also {
            if (logEnable) {
                Log.d(TAG, "prepare host: ${it.hashCode()}")
            }
            it.prepareHost { readyHost ->
                if (logEnable) {
                    Log.d(TAG, "ready host: ${readyHost.hashCode()}")
                }
                addReadyHostToPool(readyHost)
            }
        }
    }
}