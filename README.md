# Campora（校园助手）

<p align="center">
  <strong>面向高校学生的原生 Android 校园服务客户端</strong>
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: MPL-2.0" src="https://img.shields.io/badge/License-MPL--2.0-299D7C.svg"></a>
  <img alt="Platform: Android 12+" src="https://img.shields.io/badge/Android-12%2B%20(API%2031%2B)-0E4F43.svg">
  <img alt="Kotlin & Jetpack Compose" src="https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20Material%203-1C1C1E.svg">
  <a href="https://campora.cn"><img alt="Website: campora.cn" src="https://img.shields.io/badge/Website-campora.cn-299D7C.svg"></a>
</p>

<p align="center">
  <a href="https://campora.cn">官网</a> ·
  <a href="https://github.com/campora-team/campora-android/releases/latest">下载最新版本</a> ·
  <a href="https://campora.cn/privacy">隐私政策</a> ·
  <a href="https://campora.cn/terms">使用条款</a> ·
  <a href="https://campora.cn/licenses">开源许可</a>
</p>

Campora 是一款免费、无广告的原生 Android 校园应用。打开即可查看今天的课、待交作业、近期考试、空教室与校际班车，并支持宿舍电费趋势与本机考勤统计。各校实际支持范围见[高校支持矩阵](#高校支持矩阵)。

> **仓库边界说明**：本公开仓库仅包含 **Campora Android 客户端**（MPL-2.0）源码与客户端侧文档；服务端与官网由独立私有仓库维护。

---

## 核心特性

- **清爽浅色视觉与双设计主题**：全应用主体采用浅色 `#F2F2F7` 画布与无边框纯白卡片，搭配单浅色品牌图标与专属 `CamporaSans` 字体；支持 **经典（Classic）** 与 **Liquid Glass（Glasmio v0.1.7）** 双设计主题，桌面课程小组件独立适配浅色与深色壁纸。
- **四独立返回栈与自定义「日常」**：主页、日常、功能、我的四个主标签各自维护独立返回栈，配合固定顶栏矢量形变与 80% 宽侧推面板；支持在「功能」页从 8 项校内功能中自由增删与排序「日常」顶部频道。
- **教务查询、宿舍电费与本机考勤**：覆盖周/日课表与作业截止胶囊、成绩查询与跨学期 GPA 趋势图、未来 30 天近期考试与半屏抽屉预览、空教室筛选、沙河公寓宿舍电费（余额、平滑每日用电曲线与充值流水）、双校区离线 WebP 地图、校际班车倒计时以及本机「考勤记录」（点名 / 旷课统计）。
- **四步引导、Campora ID 与本地加密**：首次启动提供四步共享元素引导，支持 6 格邮箱验证码与 QQ 互联登录（完全可选）、活跃设备会话管理与藏书票铭牌；学校凭据、教务缓存与考勤记录仅通过 Android Keystore（AES-256-GCM）按同校同学号隔离留存本机；匿名使用统计默认关闭、严格自愿。
- **本地提醒、桌面小组件与实用工具**：基于本机课表、作业、考试与班车的离线提醒（支持 Android 16 实时更新提醒适配）、Jetpack Glance 桌面课程小组件、ZXing-C++ 离线相机/相册扫码、独立全屏搜索设置页，以及统一转场的内置条款浏览与静态离线重试页。

---

## 高校支持矩阵

Campora 通过 `CampusSchools`、`SchoolProviders` 与 `CampusBusinessPolicy` 实现通用能力与学校专属业务解耦：

| 高校 | 标识 | 认证与会话 | 教务与校园服务 | 当前状态 |
|---|---|---|---|---|
| 未选择学校 | `none` | Campora ID / QQ（可选） | 通用工具、提醒与偏好设置 | 已实现 |
| 北京邮电大学（BUPT） | `bupt` | 实验性原生统一认证（CAS + 加密持久化） | 移动教务查询（课表、成绩与 GPA 趋势、考试、空教室）、教学云课程与作业同步、沙河公寓宿舍电费、本机考勤记录、双校区离线 WebP 地图、校际班车时刻与倒计时、官网通知及受控免密校内网页直达 | 实验性 / 持续真机验证中 |
| 天津科技大学（TUST） | `tust` | 实验性原生 CAS + 二次认证 | 滨海 / 河西校区选择（教务及校园服务尚未接入） | 部分实现 |

> 详细接口边界与实验性限制见 [业务接口契约](docs/API.md)、[高校认证说明](docs/SCHOOL_AUTH.md) 与 [已知问题](docs/KNOWN_ISSUES.md)。

---

## 项目结构

```text
campora-android/
├── app/                     # Android 主应用模块（applicationId: cn.campora.app）
│   └── src/main/
│       ├── kotlin/cn/campora/app/
│       │   ├── data/        # DataStore、校园偏好、云端 API 与账户仓库
│       │   ├── design/      # 设计系统、色板、顶/底栏、抽屉与触觉
│       │   ├── feature/     # home / academic / account / settings / scanner 业务模块
│       │   ├── motion/      # Campus Motion 2.1 转场、形变、侧推面板与动效
│       │   ├── navigation/  # 四主标签与二级页面路由
│       │   ├── news/        # 校园资讯与官网通知模块
│       │   ├── reminder/    # 本地提醒调度与系统实时更新适配
│       │   ├── school/      # 多高校抽象与 bupt/、tust/ 专属实现
│       │   └── widget/      # Jetpack Glance 桌面课程小组件
│       ├── res/             # 按 6+1 职责域组织的资源目录（见 docs/RESOURCES.md）
│       └── assets/          # 学校参考数据、离线 WebP 地图与静态离线重试页
├── gradle/                  # Glasmio 图标补丁（glasmio-tab-icons.patch）等构建配置
├── macrobenchmark/          # 本地转场与性能基准测试模块
├── third_party/glasmio/     # Liquid Glass 依赖子模块（固定 v0.1.7）
├── scripts/                 # QQ SDK 校验与 SFCompose 资源处理脚本
├── docs/                    # 架构、设计系统、签名、测试与项目状态文档
└── .github/                 # CI 工作流与 PR / Issue 模板
```

---

## 本地构建

请确保 Git 已加入 `PATH`。Gradle 会在 `.gradle/campora-glasmio/` 内为固定版本的 Glasmio UI 应用[图标补丁](gradle/glasmio-tab-icons.patch)，不会改动子模块工作树。

### 环境要求

- **JDK**：21（Temurin 推荐）
- **Android SDK**：`compileSdk 37.1`、`targetSdk 36`、`minSdk 31`
- **构建工具**：AGP `9.4.1` / Gradle `9.6`（使用仓库自带 `./gradlew`）、Build Tools `36.0.0`、NDK `27.1.12297006`、CMake `3.22.1`
- **其他工具**：Git、Python 3（`python3` 需在 `PATH` 中可用）

### 克隆与编译

```bash
git clone --recursive https://github.com/campora-team/campora-android.git
cd campora-android

# 如已普通克隆，请先拉取固定版本的 Glasmio 子模块
git submodule update --init --recursive

# 准备第三方依赖与 SFCompose 资源输入
python3 scripts/prepare_qq_sdk.py
python3 scripts/prepare_sfcompose_sources.py

# 运行单元测试、Lint 与 Debug 构建
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

### 正式签名构建

未配置签名环境变量时，`:app:assembleRelease` 仅产出未签名 APK（不可安装）。正式发布 APK 仅在 `main` 分支的受控 CI 环境中通过六项仓库 Secrets 完成 **V2 + V3** 固定签名与指纹校验，详见 [签名与发布指南](docs/SIGNING.md)。

---

## 文档导航

完整文档目录见 [docs/README.md](docs/README.md)，常用入口：

- [开发协作指令（AGENTS.md）](AGENTS.md) — 工程红线、分支/提交规范与版本递增规则
- [架构总览](docs/ARCHITECTURE.md) — 模块边界、核心组件与包结构说明
- [设计系统](docs/DESIGN_SYSTEM.md) / [Liquid Glass](docs/LIQUID_GLASS.md) — 视觉规范与双主题说明
- [资源目录规范](docs/RESOURCES.md) — `app/src/main/res/` 职责域划分与命名约束
- [身份与数据规则](docs/MIGRATION.md) — 包名一致性与本机加密缓存规则
- [实时状态](docs/PROJECT_STATE.md) / [更新日志](CHANGELOG.md) / [已知问题](docs/KNOWN_ISSUES.md)

---

## 参与贡献

欢迎通过 Issue 反馈问题或通过 Pull Request 提交改进：

1. 阅读 [AGENTS.md](AGENTS.md) 了解分支、版本与代码约束。
2. 从最新 `main` 切出语义分支：`feat/*`、`fix/*`、`refactor/*`、`docs/*` 或 `chore/*`。
3. 提交信息与 PR 标题遵循 **Conventional Commits**（如 `feat(timetable): 支持自定义周次显示`、`fix(auth): 修复会话失效后未清理状态`）。
4. 涉及 `app/` 的改动请按规范递增 `app/build.gradle.kts` 中的 `versionName` 与 `versionCode`，并确保单元测试与 Lint 通过。

---

## 开源许可与第三方声明

- 本仓库原创客户端代码采用 **[Mozilla Public License 2.0 (MPL-2.0)](LICENSE)** 协议开源（此前已发布版本仍适用发布时的原许可）。
- **特别说明**：Campora 品牌名称与品牌图标、专属字体 `CamporaSans`、各高校校徽/校园地图资料、以及构建期拉取的第三方商业 SDK（如腾讯 QQ 互联 SDK 3.5.20）与上游素材，均各自遵循其原有版权与许可条款，不包含在本仓库 MPL-2.0 代码授权范围内。详见 [许可审计记录](docs/LICENSE_AUDIT.md) 与 [docs/licenses/](docs/licenses/)。
