# 衣格 YIGE · Android 平板原生应用

Kotlin + Jetpack Compose 从零实现的「衣格 YIGE」安卓平板横屏优先的个人衣橱 / 穿搭记录 App。
把网页原型《衣格 · 安卓平板原型 v2》完整迁移为原生应用，其中 **ModelRingLookbook 环形轮播 + 穿搭选购组件** 为 Compose 原生复刻（无 WebView、无内嵌 HTML）。

## 功能概览

- **穿搭日记**：3 套预置日记，人体模型与陈列页同款，配色调色板与单品清单。
- **衣橱**：单品网格 / 分类筛选 / 搜索；「+」支持从相册选图、粘贴商品链接，「拍照 / 截图识别」导入。
- **系统分享导入**：在其他 App 分享商品文字链接或图片到「衣格」即可添加；淘宝 / 京东 / 拼多多 / 小红书 / 抖音等加密平台给出提示，普通网页自动读取标题与主图。
- **AI 抠图**：导入单品自动去除背景只保留衣服（BRIA RMBG-1.4 ONNX，透明 PNG）；更换人体图时端侧 MODNet 人像抠图并裁切全身。
- **试穿**：挑单品 → 生成试穿搭配（默认 mock 后端，离线可用）。
- **陈列**：环形轮播 / 网格两种模式（ModelRingLookbook 原生实现）。
- **个人资料**：点击左下角头像打开「个人资料」弹层，可更换 / 移除头像并从相册居中裁方压缩保存，可修改昵称（16 字以内），未设置头像时显示昵称首字（默认 LX）。
- **设置**：AI 服务配置、外观与数据管理、检查更新（读取 GitHub Releases）。

## 端侧 AI 模型

| 文件 | 大小 | 说明 |
| --- | --- | --- |
| `app/src/main/assets/models/modnet.onnx` | ~25MB | 人像抠图（更换人体图），已入库 |
| `app/src/main/assets/models/bria-rmbg.onnx` | ~168MB | 衣物抠图（导入单品去背景），**未入库**：超过 GitHub 单文件 100MB 限制。构建前手动放到该路径即可启用；缺失时仍可正常构建运行，导入单品自动回退为原图 |

## 工程信息

| 项 | 值 |
| --- | --- |
| 包名 | `com.yige.tablet` |
| 应用名 | 衣格 |
| 语言 | Kotlin 2.2.21（K2） |
| 构建 | Gradle 8.14.3 + AGP 8.13.0 + version catalog（`gradle/libs.versions.toml`） |
| SDK | compileSdk 37 / targetSdk 35 / minSdk 26 |
| UI | Jetpack Compose（BOM 2024.12.01）+ Material 3 + material3-window-size-class |
| 数据 | Room 2.7.1（KSP）+ DataStore Preferences + kotlinx.serialization |
| 图片 | Coil 3（assets / file URI） |
| DI | 手写 `AppContainer`（未使用 Hilt） |
| 导航 | 单 Activity；四视图枚举 + `AnimatedContent` 切换 |

## 构建

```bash
# 常规（需要网络访问 services.gradle.org 拉取 Gradle 发行版）
./gradlew assembleDebug
./gradlew test

# 本机（services.gradle.org 不可达时）直接用已缓存的 Gradle 8.14.3 二进制
"C:/Users/Lenovo/.gradle/wrapper/dists/gradle-8.14.3-bin/6dfh90oq25wdtxg2k45yqq4e/gradle-8.14.3/bin/gradle" assembleDebug
```

依赖仓库已在 `settings.gradle.kts` 配置阿里云镜像（google / central / gradle-plugin），国内网络开箱即用。

JDK 要求：17+（本机使用 `C:/Users/Lenovo/.jdks/ms-21.0.11`）。

## 模块划分

```
app/src/main/java/com/yige/tablet/
├── MainActivity.kt               # 单 Activity
├── YigeApp.kt                    # Application + AppContainer（手写 DI）
├── ui/
│   ├── theme/                    # Color / Type / Shape / Motion / Dimens / Theme
│   ├── icons/                    # YigeIcons.kt（SVG path → ImageVector）
│   ├── components/               # GarmentVectors.kt（11 件单品插画）、ItemDetailSheet.kt
│   ├── shell/                    # YigeShell.kt（Rail + TopBar + 视图切换 + Toast + 设置）
│   ├── diary/                    # DiaryScreen / DiaryViewModel / FigureCanvas
│   ├── closet/                   # ClosetScreen / ClosetViewModel / ItemCard
│   ├── fit/                      # FitScreen / FitViewModel / FitState
│   └── lookbook/                 # ★ ModelRingLookbook 原生复刻
│        ├── ModelRingLookbook.kt     # @Composable 入口
│        ├── LookbookState.kt         # options / controller
│        ├── LookbookModel.kt         # 数据结构 + 默认 9 套
│        ├── RingMath.kt              # 环形投影 / GRID / 舞台矩形（纯函数，含单测）
│        ├── Spring.kt                # 临界阻尼弹簧 k=95 c=2√95
│        ├── LookbookGestures.kt      # 拖拽 / 滚轮
│        ├── LookbookRingLayer.kt     # 环形与 GRID 层（人物节点）
│        ├── LookbookChrome.kt        # 顶栏 / 角标 / 胶囊 / INDEX / 自动播放
│        ├── LookbookDetail.kt        # 详情 FLIP + 热点
│        └── LookbookReceipt.kt       # 小票（打印动画 steps(18) + 两步加购）
├── data/
│   ├── db/                       # Entities / Daos / Converters / YigeDatabase / Seed
│   ├── prefs/                    # SettingsStore（DataStore）
│   ├── repo/                     # OutfitRepository / ItemRepository / FigureRepository
│   └── fit/                      # FitService + MockFitService + RemoteFitService
└── util/                         # ToastHost / Formats / BlurCompat
```

## 占位素材说明（重要）

随提示词提供的 `衣格-平板原型-v2.html` 与 `ModelRingLookbook-代码包.zip` 未取得，工程内素材为**同尺寸占位图**：

| 文件 | 尺寸 | 替换方式 |
| --- | --- | --- |
| `assets/looks/look-1..9.png` | 1161×2031 透明 | 用原图覆盖同名文件 |
| `assets/thumbs/look-1..9.png` | 340×595 透明 | 同上 |
| `assets/figures/figure-a..c.png` | 900×1500 透明 | 同上 |
| `assets/figures/photo-a..c.jpg` | 900×1200 | 同上 |

`Seed.kt` 中的 11 件单品与 3 套日记按提示词数值实现；`LookbookModel.kt` 的 9 套 look（款名 / 价格 / 尺码 / 热点）按提示词约束（look-3 总价 ¥274，整套 −10% → ¥246.60）重建，拿到原始 `defaultLooks` 后逐字段覆盖即可。

## 离线 / 联网

- 只有「试穿生成」需要联网（`RemoteFitService`，`BuildConfig.FIT_BACKEND` 默认 `mock` 完全离线）。
- 日记 / 衣橱 / 环形陈列 / 图片全部本地（Room + assets + filesDir）。
- Manifest 仅声明 `INTERNET` 权限。

## 验证

```bash
./gradlew test          # RingMath / Spring 单元测试（14 个，debug + release 双变体全绿）
./gradlew assembleDebug # 产出 app/build/outputs/apk/debug/app-debug.apk
./gradlew lintDebug     # Android Lint
```
