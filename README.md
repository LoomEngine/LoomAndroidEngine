# LoomAndroidEngine

LoomAndroidEngine 是一个基于 Android 的高性能 React Native 宿主框架，专为动态模块加载场景设计。它通过预热 React Native 实例并动态注入业务 Bundle，实现了近乎秒开的启动体验。

## 项目结构

- **`LoomEngine`**: 核心库模块，包含宿主引擎、实例池管理器和动态加载工具。
- **`app`**: 壳应用程序模块，用于演示 `LoomEngine` 的使用方法（目前为占位工程）。

## 文档

有关如何使用引擎的详细信息，请参阅 [LoomEngine 说明文档](LoomEngine/README.md)。

## 核心概念

### 预热 (实例池)
引擎维护了一个“热” `ReactNativeHost` 实例池，这些实例已经预先加载了通用的基础 Bundle（Common Bundle）。这避免了为每个新 Activity 初始化全新 React Native 上下文的高昂成本。

### 动态加载
通过专门的桥接工具，LoomEngine 可以在运行时将次级脚本（业务 Bundle）加载到已激活的 React Native 实例中。

### 资源回收
宿主实例通过引用计数进行管理，允许它们在不同的 Activity 之间复用，并在不再需要时自动清理。

## 开源协议

本项目采用 [Mozilla Public License 2.0](LICENSE) 开源协议。
