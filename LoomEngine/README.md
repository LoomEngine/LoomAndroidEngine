# LoomEngine (Android)

LoomEngine 是一个针对性能优化的 Android 端 React Native 宿主解决方案。它提供了 React Native 实例预热、回收和动态脚本加载等高级功能，大幅降低了动态 Bundle 的启动时间。

## 核心特性

- **热实例池 (Warm Instance Pool)**：维护预先初始化的 `ReactNativeHost` 实例池。
- **动态脚本加载**：支持将次级业务 Bundle（从 Assets 或文件系统）加载到已预热的引擎中。
- **实例回收机制**：通过引用计数自动管理和回收 `ReactNativeHost` 实例。
- **多 Bundle 支持**：设计用于一个通用基础 Bundle 加多个特定业务动态 Bundle 的架构。
- **开发者模式**：内置支持 React Native 开发者工具和热重载。

## 快速入门

### 1. 初始化 LoomEngine

在您的 `Application` 类中，使用 `Builder` 模式初始化 `LoomEngine`：

```kotlin
val loomEngine = LoomEngine.Builder(application)
    .commonAssetsBundle("common.android.bundle") // 设置基础公共 Bundle
    .packages(listOf(MainReactPackage(), MyCustomPackage())) // 添加 ReactPackages
    .enableEngineLog(true)
    .build()

// 预热引擎
loomEngine.initEngine()
```

### 2. 实现动态 Activity

继承 `DynamicLoomActivity` 创建一个可以加载动态 Bundle 的 Activity：

```kotlin
class MyDynamicActivity : DynamicLoomActivity() {

    override fun getLoomEngine(): LoomEngine = (application as MyApp).loomEngine

    override fun getRNBundle(): RNBundle {
        return RNBundle(
            appName = "MyBusinessModule",
            scriptType = ScriptType.ASSETS, // 或者 ScriptType.FILE
            scriptSource = "business.android.bundle"
        )
    }

    override fun getLaunchOptions(): Bundle? {
        return Bundle().apply {
            putString("param", "value")
        }
    }

    override fun isDebugger(): Boolean = BuildConfig.DEBUG
}
```

## 架构说明

该项目由以下核心组件构成：

- **`LoomEngine`**：配置和初始化的主要入口。
- **`DynamicLoomEngineHostManager`**：管理 `RecyclerLoomEngineHost` 池，处理实例分配和回收。
- **`DynamicLoomActivity`**：基础 Activity，处理生命周期和 React Native 模块的动态加载。
- **`RNBundle`**：配置 Bundle 属性（应用名称、来源和类型）的数据类。
- **`ScriptLoadUtil` & `BridgeUtil`**：通过操作 React Native 的 `CatalystInstance` 实现动态注入脚本的工具类。

## Bundle 加载类型

| 类型 | 来源 | 说明 |
| :--- | :--- | :--- |
| `ASSETS` | Android Assets | 从应用程序的 `assets/` 文件夹加载 Bundle。 |
| `FILE` | 内部存储 | 从应用程序内部数据目录（`files/`）加载 Bundle。 |
| `NETWORK` | 远程 URL | (实验性) 为未来网络加载预留的占位符。 |

## 宿主生命周期与回收

LoomEngine 使用引用计数机制管理预热宿主：

1. **拉取 (Pull)**：`DynamicLoomActivity` 启动时，从池中获取一个 "READY" 状态的宿主。
2. **使用 (Use)**：如果宿主已加载过相同的 Bundle（缓存命中），其引用计数增加。
3. **释放 (Release)**：Activity 销毁时释放宿主。当引用计数归零时，宿主将被清理并返回池中或重新初始化。

## 常见问题

- **引擎日志**：在 Builder 中开启 `.enableEngineLog(true)` 以追踪宿主池的操作。
- **基础 Bundle**：确保公共 Bundle 已正确构建，并包含动态 Bundle 所需的所有公共依赖。
- **React Native 版本**：此引擎专为现代 React Native 版本设计，默认启用 Hermes。

## 开源协议

本项目采用 [Mozilla Public License 2.0](LICENSE) 开源协议。
