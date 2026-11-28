# 布局

> 只记录「长什么样、用了哪些 M3 组件」，不写 M3 规范正文，也不定非 M3 规矩。
> 视觉/组件默认严格遵守 Material 3（baseline）；改 UI 先改 [`preview/`](preview/)，评审通过后再实现。

## 窗口适配（始终双列）

> 低配车机也是同一套系统、只是屏幕尺寸不同，所以**布局始终双列**，不做单列/窄窗；窗口变化只改列宽。

- 栏宽 `1.25fr : 1fr`、间距 16dp、页边距 16dp 固定；不因窗口大小改结构。
- 高度不足时（约 <800dp 画布高）：**左列整列滚动、说明卡保持完整高度**（不被压扁）；右列日志卡内滚；状态卡不压缩字阶。
- 宽度变化只影响两列列宽与文字折行，不改变结构。
- 预览「窗口」下拉提供三档：`1706×880`（基准）/ `1280×720`（小屏）/ `1024×600`（低配）。
- Compose 用同一套规则：只按窗口**高度**决定左列是否整列滚动，无宽度断点分支。

## 主界面结构（始终双列）

```
TopAppBar 64dp（标题 titleLarge「音量锁」；右侧 actions：主题三段控件 + 「关于」TextButton）
  —— 系统 ActionBar 已在 `Theme.VolumeLock` 里关掉，保证页面上只有一个标题
──────────────────────────────────────────────────────────────────────────
双栏，栏距 16dp
┌─ 左栏 1.25fr ────────────────────────┐ ┌─ 右栏 1fr ───────────────────────┐
│ Card「音量锁」                        │ │ Card「最近事件」（吃满右栏高度）   │
│   titleMedium + 状态 bodyMedium       │ │   titleMedium + labelSmall「共 N 条」│
│   Switch（主操作，右对齐）             │ │   ── 分隔线 ──                    │
│   当前媒体音量（仅开启时显示）          │ │   LazyColumn 卡片内滚动 + 4dp 细条 │
│     labelSmall + 数值 24/32 + /30     │ │   行间 HorizontalDivider          │
│                                       │ │   FilledTonalButton「回到最新」    │
│ Card「使用说明」（吃满剩余高度）        │ │   （滚动离开底部时出现）           │
│   使用提示 3 条 / 分隔线 / 边界 4 条   │ │                                   │
│   footer note 贴底                     │ │                                   │
└───────────────────────────────────────┘ └───────────────────────────────────┘
```

容器色（全部取自 M3 color role）：

| 卡片 | 容器 |
|---|---|
| 音量锁 · 已生效 | `primaryContainer`（文字 `onPrimaryContainer`） |
| 音量锁 · 已关闭 | `surfaceContainerHighest` |
| 音量锁 · 连接中 | `surfaceContainerHigh`（未就绪 ≠ 已成功） |
| 音量锁 · 通道异常 | `errorContainer`（文字 `onErrorContainer`） |
| 最近事件 / 使用说明 | `surfaceContainerHighest` |

## 状态矩阵

| 开关 | 通道 | 状态文案（bodyMedium） | 音量行 | 日志 |
|---|---|---|---|---|
| 关 | — | 已关闭 · 按键为原厂行为 | **隐藏** | 空态「开关关闭，暂无事件」 |
| 开 | 连接中 | 连接中… 稍候 | 显示 | 正常 |
| 开 | 就绪 | 已生效 · 只调媒体音量 | 显示 | 正常 |
| 开 | 断开 | 通道异常 · 按键已回落原厂 | 显示 | 正常（记一条错误，`error` 色） |

> 音量行只在**开关打开**时出现；关闭态不显示「—」占位。

## 最近事件卡

- **始终是卡片内 `LazyColumn` 滚动**（页面不滚），右侧 4dp 细滚动条；不受窗口尺寸影响。
- 行解剖对齐 M3 ListItem：`时间（labelSmall，等宽）+ 事件（bodyMedium）`，第二行 `详情（bodySmall, onSurfaceVariant）`；行间 `HorizontalDivider`。
- 顶部：标题 + `labelSmall`「共 N 条」；错误行事件文字用 `error` 色。
- **「回到最新」** `FilledTonalButton`：仅在卡片可滚且被上滑离开底部时出现；点击平滑滚到最新；列表底部预留 56dp 防遮挡。
- 新事件到达时：若用户停在底部则自动跟到最新；已上滑则不打扰，只露「回到最新」。
- 空态：居中文案「暂无事件」/「开关关闭，暂无事件」。
- **条数上限**：界面最多渲染最近 **50** 条（始终一致），页面长度有界；完整历史只写 JSONL 文件（2MB 轮转），排障时用 adb 拉取。

## 使用说明卡

- 吃满左栏剩余高度；内容超高时卡内正文滚动（标题与 footer 固定，同样 4dp 细滚动条）。**不再单独显示版本号**（版本见包信息）。
- 两节：**使用提示**（3 条）、**边界与限制**（4 条），节间 `HorizontalDivider`；footer 说明贴底（高度充足时）。
- 矮窗口（约 <800dp 画布高）时不固定高度，改为随左列整列滚动、保持完整高度。
- 列表项为「圆点 + 正文」，圆点用 `primary`；正文不超过两行。

## 关于弹窗

- 由顶栏「关于」打开，M3 `AlertDialog`；关闭按钮在右下。
- 字段（label + value 两列，`labelMedium` / `bodyMedium`）：软件名、包名（等宽）、版本、构建时间、提交（等宽）、开源许可、仓库（等宽）。
- 数据来源：版本取 `BuildConfig.VERSION_NAME/VERSION_CODE`；构建时间与提交由 Gradle `buildConfigField` 注入；许可与仓库在 `strings.xml`。

## 组件

`Scaffold`、`TopAppBar`、`Card`、`Switch`、`FilledTonalButton`（回到最新）、`LazyColumn`、`HorizontalDivider`、
`Text`（titleMedium / titleSmall / bodyMedium / bodySmall / labelSmall / headlineSmall）、
自绘 4dp 滚动条（左列整列滚动与卡片内共用）。

## 预览

`preview/index.html`：

- 布局始终双列；控件有三个：**「场景」下拉**、**「浅色/深色」按钮**、**「窗口」下拉**（1706×880 基准 / 1280×720 小屏 / 1024×600 低配）；
- 应用内控件（开关、主题三段、关于按钮、回到最新）**只做静态展示，不绑定交互**；
- 窗口尺寸用参数核对：`?w=1024&h=600`、`?clean=1` 隐藏控件、`?scene=` `?theme=` 直达。
- 截图存 `screenshots/`（不入库）。

## 不做通话检测

- 车机通话**完全不经 `AudioManager`**（实测 mode 全程 `MODE_NORMAL`，"In ring or call" 恒 false），三方 App 也没有可见的 active 播放器可判；
- 产品上接受：**通话中按音量键仍只调媒体音量，通话音量用中控或手机调**（已写进界面「边界与限制」）；
- 因此 App **不注册任何通话/蓝牙监听**，少一块易碎逻辑。

## 与其它文档

- 通道与按键状态机 → [`../docs/ARCHITECTURE.md`](../docs/ARCHITECTURE.md)
- 构建、安装、现场验证 → [`../README.md`](../README.md)