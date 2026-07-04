# HEARAID — 蓝牙耳机助听器安卓应用

> 把普通蓝牙耳机变成听障人士 / 老年人的助听器：手机麦克风采集 → 实时音频处理 → 蓝牙耳机播放。

## 一、产品定位

- **目标用户**：听障人士、听力下降的老年人。
- **核心价值**：无需购买昂贵专用助听器，用已有手机 + 普通蓝牙耳机即可获得基础听力辅助。
- **设计原则**：界面极简、大字体大按钮、低延迟、保护残余听力。

## 二、技术方案

| 维度 | 选型 | 说明 |
|------|------|------|
| 语言 | Kotlin | 官方推荐 |
| 最低 SDK | Android 7.0 (API 24) | 覆盖绝大多数设备，蓝牙 LE 支持完善 |
| 目标 SDK | Android 14 (API 34) | 满足最新上架要求 |
| UI | Jetpack Compose | 大控件、易适配 |
| 音频采集 | AudioRecord (MIC) | 48kHz / 单声道 / 16bit |
| 音频播放 | AudioTrack (低延迟模式) | 路由到蓝牙耳机 |
| 蓝牙 | 经典蓝牙 A2DP + HFP | 兼容普通蓝牙耳机 |
| 持久化 | DataStore Preferences | 音量、降噪、听力档案 |
| 架构 | MVVM + 前台服务 | UI 与音频管线解耦 |

## 三、项目结构

```
HEARAID/
├── settings.gradle.kts            # 多模块设置
├── build.gradle.kts               # 顶层插件声明
├── gradle.properties              # JVM / AndroidX 配置
├── gradle/wrapper/                # Gradle Wrapper
├── .gitignore
├── PROJECT_PLAN.md                # 本文档
└── app/
    ├── build.gradle.kts           # 应用模块依赖
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml        # 权限 / 服务 / Activity 声明
        │   ├── java/com/hearaid/
        │   │   ├── HearAidApplication.kt  # 应用入口
        │   │   ├── ui/
        │   │   │   ├── MainActivity.kt            # Compose 宿主
        │   │   │   ├── theme/HearAidTheme.kt      # 主题配色
        │   │   │   ├── screen/MainScreen.kt       # 主界面组合
        │   │   │   ├── screen/MainScreenContent.kt# 大按钮布局
        │   │   │   └── viewmodel/HearingAidViewModel.kt
        │   │   ├── service/
        │   │   │   └── HearingAidService.kt       # 前台服务，常驻运行
        │   │   ├── audio/                          # ★ 核心：音频管线
        │   │   │   ├── AudioPipeline.kt            # 采集→处理→播放主循环
        │   │   │   ├── AudioProcessor.kt           # 处理链编排
        │   │   │   ├── Effects.kt                  # 增益/噪声门/压限
        │   │   │   └── Equalizer.kt                # 多频段均衡补偿
        │   │   ├── bluetooth/
        │   │   │   └── BluetoothController.kt      # 蓝牙耳机连接管理
        │   │   ├── data/
        │   │   │   ├── HearingProfile.kt           # 听力档案数据模型
        │   │   │   └── SettingsRepository.kt       # DataStore 持久化
        │   │   └── permission/
        │   │       └── PermissionHelper.kt         # 运行时权限
        │   └── res/
        │       ├── values/ (strings/colors/themes)
        │       ├── xml/ (backup_rules / data_extraction_rules)
        │       ├── drawable/ (ic_launcher_foreground)
        │       └── mipmap-anydpi-v26/ (自适应图标)
        └── test/java/com/hearaid/audio/
            └── AudioProcessorTest.kt               # 增益/压限单元测试
```

## 四、核心功能与音频处理链

```
麦克风 ──► AudioRecord ──► [增益 Gain] ──► [噪声门 NoiseGate]
                                                  │
                                                  ▼
蓝牙耳机 ◄── AudioTrack ◄── [压限 Compressor] ◄── [均衡 EQ(按听力曲线)]
```

1. **增益放大**：0..1 映射到 1x~30x 线性增益，核心听障补偿。
2. **噪声门限**：低于阈值的样本置零，抑制环境底噪。
3. **多频段均衡**：低/中/高三频段增益，默认提升高频（补偿老年性高频损失）；可由听力测试结果驱动。
4. **动态压缩**：超过阈值信号压缩，避免骤响刺耳、保护残余听力。

## 五、权限

| 权限 | 用途 |
|------|------|
| RECORD_AUDIO | 采集麦克风声音 |
| BLUETOOTH_CONNECT / BLUETOOTH_SCAN (12+) | 连接蓝牙耳机 |
| FOREGROUND_SERVICE + MICROPHONE | 后台常驻录音播放 |
| POST_NOTIFICATIONS (13+) | 前台服务通知 |

## 六、开发里程碑

- [x] M1：权限申请 + 前台服务启停 + 音频管线打通（含 A2DP/SCO 路由切换）
- [x] M2：增益 / 降噪 / 均衡 / 压限 实时生效与参数下发
- [x] M3：蓝牙耳机选择弹窗 + 连接状态 + 路由切换
- [x] M4-无障碍：TTS 语音报读（按键朗读名称）+ 开关
- [x] M5：DataStore 设置持久化 + 默认最佳值 + 启动恢复
- [x] M6：老人友好 UI（大字体 / 大按钮 / 路由切换 / 默认最佳设置）
- [ ] M7：听力测试流程（纯音测听 → 生成听力档案 → 写入 EQ）—— 待后续迭代
- [ ] M8：低延迟调优、稳定性与机型适配（需真机验证）

## 七、构建与验证

- **核心算法验证**：纯 Kotlin 的音频处理模块（增益/噪声门/均衡/压限）已用独立 Kotlin 编译器编译通过，10 项冒烟测试全部 PASS（不溢出、不削顶、链路完整、听力档案可应用）。
- **完整 APK 构建**：需在装有 Android SDK 的开发机上执行 `./gradlew assembleDebug`。本仓库已配置阿里云 Maven 镜像（见 `settings.gradle.kts`），国内构建稳定；若在海外可改回官方 `google()` / `mavenCentral()`。
- 编译器在验证阶段已修复一处可见性缺陷（`AudioProcessor.equalizer` 私有化后改为对外暴露 `applyHearingProfile` 方法）。

## 八、关键风险与对策

- **延迟**：蓝牙耳机端到端延迟通常 100~200ms，可能产生回声感。对策：分块最小化 + 提示用户使用低延迟耳机；后续可探索 SCO 通话通道（延迟更低但音质差）。
- **系统限制**：Android 不允许第三方直接强制连接指定蓝牙设备，需引导用户经系统蓝牙设置配对，App 端仅做状态感知与路由。
- **听损安全**：增益上限与压限保护，避免进一步损伤听力。
