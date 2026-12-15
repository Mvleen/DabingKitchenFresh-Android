# 🍳 大饼鲜厨记 Android（DabingKitchenFresh）

一款基于 **Jetpack Compose + Material 3** 打造的原生家庭厨房保鲜管理与智能下厨助手，涵盖 **冰箱 FIFO 批次保鲜、临期优先智能荐菜、拍照识菜入库、沉浸式下厨模式、多路超级岛厨房计时器、14 关节 Live2D 大饼小厨娘动效** 以及可选的 **自建 NAS 跨端无损双向同步**。

项目采用单代码库双产品风味（Product Flavors）架构，同时维护面向应用商店的 **端侧离线合规版（`store`）** 与面向自建家庭服务器的 **自用同步版（`personal`）**。

---

## ✨ 核心特性

- **双风味架构（`store` vs `personal`）**
  - **`store`（应用商店合规离线版，`com.dabing.kitchenfresh`）**：开箱纯离线可用，零私有域名/私网 IP、零遥测与 GMS 依赖；冷启动隐私同意门禁、剥离自更新与电池白名单权限、全站强制 HTTPS。
  - **`personal`（家庭自建同步版，`com.home.dabingkitchenfresh`）**：保留内网 Wi-Fi 与公网 IPv6 TLS 智能双模路由、跨端（Android ⇄ iPadOS）UUID 确定性无损合并、实拍图增量双向同步及应用内流式自更新。
- **端侧 TFLite + 多模型 AI 识菜与大厨现查**
  - `store` 版内置 **TensorFlow Lite 量化 MobileNetV2（3.4 MB）** + 中心主体 HSV 色彩特征融合引擎，无需联网即可毫秒级映射至 **153 种中国家庭常见食材词库**（自动带出默认保鲜天数与储存贴士）。
  - 支持用户按需自备 Key 接入 **智谱 BigModel、硅基流动 SiliconFlow、通义千问 DashScope、DeepSeek 及任意 OpenAI 兼容接口**（`store` 版）或 **Google AI Studio Gemini API**（`personal` 版），实现高精度视觉识菜与结合冰箱余料的 AI 菜谱定制。
- **冰箱 FIFO 保鲜管理与智能荐菜**
  - 支持同一食材多批次入库，按「未过期优先 + 最早到期优先」的 **FIFO 规则** 自动扣减库存，做菜扣减支持 **一键幂等撤销** 并按原批次元数据无损还原。
  - 内置每日推荐打分引擎：综合 **临期抢救权重（0/1/2/3/4+ 天阶梯）**、**食材齐备度**、**收藏偏好** 与 **近 2 天已做冷却防重复** 实时排序，并联动买菜清单一键补齐缺口。
- **14 关节 Live2D 大饼小厨娘原生骨骼引擎**
  - 基于 Compose `Canvas` + Android `nativeCanvas` 硬件加速与预分配渲染缓存，实现 **60/120Hz 全程零 GC 抖动** 渲染；内置 5 版下厨庆祝动画 × 5 版趣味开屏动效，通过二阶弹簧解算与零分配正向运动学将空中颠勺食材、锅盖与蒸汽精准锚定到动态手腕与金锅坐标。
- **厨房多路倒计时与澎湃超级岛双协议适配**
  - 支持菜谱步骤自动解析时长并并行启动多路倒计时，以真实墙钟锚定截止时间戳彻底消除锁屏/休眠漂移，按需启停协程节拍器省电，到点以 `USAGE_ALARM` 通道播报并支持 **小米澎湃 OS 超级岛（`miui.focus.param`）** 与 **Android 16 Promoted Live Updates** 双协议实时展示。

---

## 🏗️ 系统架构

```mermaid
flowchart TD
    UI["Compose Material 3 界面层<br/>(今日推荐 / 冰箱 / 菜谱 / 买菜 / 下厨 / 设置)"]
    RIG["14 关节 Live2D 骨骼画布<br/>(ChefRigCanvas + SpringSolver)"]
    TIMER["多路厨房计时器引擎<br/>(KitchenTimerEngine)"]
    ISLAND["澎湃超级岛 & Live Updates<br/>(SuperIslandTimerNotifier)"]

    REPO["全局数据仓库<br/>(KitchenRepository · FIFO 扣减 & 原子 JSON 落盘)"]
    REC["智能荐菜引擎<br/>(RecommendationEngine)"]
    AI["AI 能力路由门面<br/>(KitchenAiCoordinator)"]

    subgraph STORE_FLAVOR["store 风味 · 合规端侧离线版"]
        TFLITE["TFLite MobileNetV2 量化模型<br/>+ HSV 中心色彩融合"]
        OPENAI["OpenAI 兼容服务<br/>(智谱 / 硅基流动 / 通义 / DeepSeek / 自定义)"]
    end

    subgraph PERSONAL_FLAVOR["personal 风味 · 自建同步版"]
        GEMINI["Gemini AI 视觉与菜谱服务<br/>(GeminiKitchenService)"]
        ROUTE["双模智能直连客户端<br/>(DualRouteClient: 局域网 650ms 探活 -> IPv6 TLS)"]
        SYNC["跨端双向无损同步引擎<br/>(NasSyncEngine · 5 路状态机 + 409 冲突合并)"]
        UPD["应用内流式自更新<br/>(AppUpdateEngine)"]
    end

    UI --> REPO
    UI --> REC
    UI --> AI
    UI --> RIG
    UI --> TIMER
    TIMER --> ISLAND
    REPO --> REC

    AI -- "store 默认离线 / 回退" --> TFLITE
    AI -- "store 自备 Key" --> OPENAI
    AI -- "personal 视觉与现查" --> GEMINI

    REPO -. "本地变更 2.5s 防抖触发" .-> SYNC
    SYNC --> ROUTE
    UPD --> ROUTE
    ROUTE -- "HTTPS + X-Kitchen-Token / 局域网 HTTP" --> NAS["自建同步服务端 (NAS)"]
```

### 双风味能力对比

| 能力维度 | `store`（商店合规版） | `personal`（自建同步版） |
| :--- | :--- | :--- |
| Application ID | `com.dabing.kitchenfresh` | `com.home.dabingkitchenfresh` |
| 离线拍照识菜 | 内置 TFLite MobileNetV2 + HSV 融合 | 轻量 HSV 色彩兜底 |
| 云端 AI 识菜 & 查菜 | 自备 OpenAI 兼容 Key（国内主流一键预设） | 自备 Google AI Studio Gemini Key |
| 自建 NAS 跨端同步 | 关闭（纯本地运行） | 开启（LAN / IPv6 TLS 双模直连 + 图片增量同步） |
| 应用内自更新 & 电池白名单 | 已完全剥离（零敏感权限） | 开启（流式下载 + FileProvider 覆盖安装） |
| 网络安全策略 | 全站强制 HTTPS（零明文放行） | 默认 HTTPS，构建期按配置动态放行局域网主机 |
| 冷启动隐私合规门禁 | 启用（同意前零网络、零权限申请） | 跳过（家庭自用免打扰） |

---

## 📁 目录结构与核心模块

```text
DabingKitchenFresh-Android/
├── app/
│   ├── build.gradle.kts                     # 双风味构建配置、BuildConfig 注入与动态网络安全 XML 生成
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml          # 公共清单与 FileProvider 声明
│       │   ├── res/xml/network_security_config.xml  # store/默认全站强制 HTTPS 策略
│       │   └── java/com/home/dabingkitchenfresh/
│       │       ├── data/                    # 数据仓库、AI 路由、端侧识图、推荐、双模路由、同步与更新
│       │       ├── model/                   # 食材/批次/菜谱/日志模型、153 种食材保鲜词库、步骤时长解析
│       │       ├── service/                 # 多路计时器引擎、超级岛通知管理、下厨音效播放
│       │       └── ui/                      # Material 3 页面、通用弹窗组件、Live2D 骨骼动画系统
│       ├── store/                           # 商店版专属 TFLite 模型资产与端侧推理工厂
│       ├── personal/                        # 自用版专属附加权限清单与轻量兜底识图工厂
│       └── test/                            # JVM 单元测试（识图映射、OpenAI 解析、初始示例数据校验）
├── local.properties.example                 # 本机同步地址、Token 与签名配置模板
└── settings.gradle.kts / build.gradle.kts   # Gradle 根配置
```

### 核心模块说明

| 模块路径 | 核心职责 |
| :--- | :--- |
| `data/KitchenRepository.kt` | 全局 `StateFlow` 业务状态仓库；实现 FIFO 先进先出扣减、做菜日志一键撤销还原、备份脱敏导入导出、远端落盘防循环门闩及崩溃安全原子 JSON 落盘。 |
| `data/RecommendationEngine.kt` | 每日智能荐菜纯函数打分引擎；融合临期抢救权重、食材齐备度、收藏加权与近 2 天冷却惩罚。 |
| `data/KitchenAiCoordinator.kt` | 双风味 AI 能力统一门面；按风味与配置自动路由至端侧 TFLite、OpenAI 兼容服务或 Gemini 服务。 |
| `data/OnDeviceVegetableRecognizer.kt` | 端侧离线识别抽象与 `LocalVegetableMapper`；将 MobileNetV2 ImageNet 标签与中心 60% 区域 HSV 色彩分布动态融合映射至 153 种中式食材。 |
| `data/DualRouteClient.kt` | 局域网 / 公网 IPv6 TLS 双模直连客户端；`Proxy.NO_PROXY` 绕代理、AAAA 优先 DNS、纯蜂窝跳内网探测、健康体标识校验与仅 HTTPS 附带 Token。 |
| `data/NasSyncEngine.kt` | 跨端无损双向同步引擎；5 路状态分流、代次防覆盖校验、HTTP 409 冲突确定性 UUID 合并及仅同步快照引用图片的差集策略。 |
| `data/AppUpdateEngine.kt` | `personal` 风味应用内自更新引擎；版本比对、私网路径改写、64 KB 流式 `.part` 刷盘原子替换与 `FileProvider` 安装意图构建。 |
| `service/KitchenTimerEngine.kt` | 多路厨房倒计时引擎；墙钟时间戳锚定防漂移、按需 500ms 协程节拍、去重刷新超级岛与 `USAGE_ALARM` 闹钟循环。 |
| `ui/rig/ChefRigCanvas.kt` | 14 关节 Live2D 大饼小厨娘原生渲染画布；5 层景深合成、356×340 逻辑等比适配与零分配正向运动学坐标解算。 |

---

## 🛠️ 技术栈与环境要求

- **构建环境**：JDK 17、Android SDK 35（`compileSdk 35` / `targetSdk 35` / `minSdk 26`）、Gradle 8.11.1、AGP 8.7.2
- **核心框架**：Kotlin 2.0.21、Jetpack Compose（BOM `2024.12.01`）+ Material 3、Kotlin Coroutines 1.9.0
- **网络与序列化**：OkHttp 4.12.0、kotlinx.serialization JSON 1.7.3、Coil Compose 2.7.0、AndroidX ExifInterface 1.3.7
- **端侧视觉推理**：TensorFlow Lite 2.16.1（仅打包于 `store` 风味，配合 `noCompress("tflite")` 零拷贝内存映射加载）
- **测试框架**：JUnit 4.13.2、org.json

---

## 🚀 快速开始与构建指南

### 1. 环境准备

确保本机已安装 **JDK 17**、**Android SDK 35** 与 **Gradle 8.11.1**，并正确配置 `ANDROID_HOME` 环境变量（或在 `local.properties` 中设置 `sdk.dir`）。

### 2. 可选：配置 `local.properties`（仅 `personal` 风味或 Release 签名需要）

若仅编译运行 `store` 商店版，**无需任何额外配置**即可直接构建。

若需构建带自建同步地址的 `personal` 风味或使用正式签名证书，请复制模板并按需填写：

```bash
cp local.properties.example local.properties
```

支持的配置项（均可通过同名环境变量覆盖，环境变量优先级高于 `local.properties`）：

| 配置键 | 用途说明 |
| :--- | :--- |
| `KF_LAN_URL` | `personal` 风味默认局域网同步地址（如 `http://192.168.1.100:8899`）；构建任务会自动将其 HTTP 主机注入动态生成的 `app/build/generated/res/generatePersonal*NetworkSecurityConfig/xml/network_security_config.xml`，无需修改任何源码。未配置时仅放行 `localhost` / `127.0.0.1`。 |
| `KF_IPV6_URL` | `personal` 风味默认公网 IPv6 TLS / HTTPS 同步地址（如 `https://sync.example.com:15056`）。 |
| `KF_SYNC_TOKEN` | `personal` 风味外网同步鉴权密钥（仅在 HTTPS 请求头 `X-Kitchen-Token` 中携带）。 |
| `KS_ALIAS` / `KS_PASS` | Release 签名密钥库别名与密码（默认读取根目录 `release.keystore`，或通过环境变量 `KS_FILE` 指定路径；未配置时自动回退 debug 签名）。 |

> [!IMPORTANT]
> `local.properties`、`release.keystore` 及 `*.jks` / `*.p12` / `*.pem` / `*.pk8` 均已加入 `.gitignore`，切勿将真实私网地址、域名、同步 Token 或签名证书提交至公开仓库。

### 3. 常用构建与验证命令

```bash
# 编译 store 商店合规版 Debug 包
gradle assembleStoreDebug

# 编译 personal 家庭自用版 Debug 包
gradle assemblePersonalDebug

# 运行 JVM 单元测试（端侧识图映射、OpenAI 解析与示例数据回归校验）
gradle testStoreDebugUnitTest

# 仅编译检查 personal 风味 Kotlin 代码与动态资源生成
gradle compilePersonalDebugKotlin

# 打包双风味 Release 安装包
gradle assembleStoreRelease assemblePersonalRelease
```

---

## 🔒 隐私与安全设计

1. **合规隐私门禁与最小权限**：`store` 风味冷启动展示《用户协议与隐私政策》同意页，用户确认前不触发任何网络访问与权限申请；完全剥离 `REQUEST_INSTALL_PACKAGES` 与电池优化白名单权限，相机与通知权限仅在对应功能触发时按需申请。
2. **凭据与隐私数据严格本地隔离**：所有 AI API Key（OpenAI 兼容 Key / Gemini Key）及本机提醒偏好仅存于设备私有 `SharedPreferences` 或本机数据文件；执行 JSON 本地备份导出与 NAS 跨端同步时自动剥离凭据字段，绝不随业务快照外发。
3. **传输安全边界**：`store` 风味全站强制 HTTPS；`personal` 风味外网 `X-Kitchen-Token` 仅允许随 `https://` 加密请求发送，局域网明文 HTTP 探测与请求绝不携带外网密钥，防止公共 Wi-Fi 同网段嗅探泄露。
4. **存储与文件安全**：主数据库采用「临时文件写入 → `fd.sync()` 刷盘 → 原子替换」机制防断电损坏，解码异常时自动带时间戳备份原文件不丢数据；实拍图读写与同步全程执行 `ImageStorage.isSafeFilename` 路径穿越防护与图片头校验。

---

## 📄 许可与说明

本项目为开源家庭厨房管理应用客户端实现，欢迎参考、二次开发与自定义部署。
