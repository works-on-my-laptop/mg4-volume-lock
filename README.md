# 音量锁 · MG4

把 MG4 车机方向盘右侧滚轮变成「只调媒体音量」的开关——导航播报时按音量键，不再把导航音量一起调小/调大。

![界面预览](docs/images/main-light.png)

界面预览使用示例数据。

## 它解决什么问题

原厂逻辑下，方向盘音量键调的是「当前正在出声的那个」音量：放歌时调音乐，导航播报时调导航。
很多人希望**导航音量固定**、按键永远只动音乐——这个 App 就是干这件事的。

- 开启后：滚轮只调**媒体**音量，导航音量不动；
- 关闭开关：完全回到原厂行为（包括原厂音量条）；
- 不需要 root，不需要系统签名；
- 开关状态会记住，下次开机自动生效。

## 下载与安装

1. 到 [Releases](../../releases) 下载最新的 `app-release.apk`；
2. 安装到车机。车机通常不开放直接点装，一般需要用 `adb` 或你熟悉的方式：

```bash
adb connect <车机IP>:5555
adb install -r -i com.zone.hmi.appstore app-release.apk
```

**安装来源不能省**：不写 `-i com.zone.hmi.appstore`，包能装上，但车机桌面不显示图标。

> 只从本仓库 Releases 下载 APK。不要从第三方站点下载。仓库内的签名密钥是公开的，签名不构成任何身份证明。

## 注意事项

- **通话中**按音量键仍然只调媒体音量——通话音量请用中控或手机调；
- **没有音量条**：这是有意的设计，按键后没有界面上浮的提示；
- 只影响方向盘滚轮，中控和车机自带的音量控件不受影响；
- 车机 **OTA 更新后可能失效**（厂商接口/权限变化），失效时按键会自动回到原厂行为。

## 免责声明

- 代码与文档按 **MIT 许可**「按现状」提供，**不提供任何明示或暗示的担保**；
- 安装、使用、卸载本软件的风险由你自行承担，包括但不限于按键行为异常、音量异常、影响其他应用；
  出现问题时最坏情况也只是按键回到原厂行为，但仍请自行评估风险；
- **只对单一车机实测**，覆盖场景有限，不保证在你的车上可用；
- **不接受 Pull Request**：项目没有维护计划，PR 会被关闭；
- 可以提 Issue，但**不保证查看或回复**；遇到问题请先看「最近事件」日志并自行排查；
- 不提供定制、不做适配、不承诺持续更新。

## 开发

两种方式都需要 Android SDK：用环境变量 `ANDROID_HOME` 或 `local.properties` 的 `sdk.dir` 指向 SDK，二选一。

### Android Studio

用 Android Studio 打开仓库即可构建：使用自带的 JBR 与仓库内的 Gradle Wrapper，不需要另装 JDK，也不依赖 mise。

### 命令行

使用 mise 提供的 Java（Temurin 21）与仓库内的 Gradle Wrapper；Windows 上用 Git Bash 运行：

```bash
mise install        # 安装 JDK 21 与开发工具
mise run debug      # 构建 debug APK
mise run build      # 构建 release APK
mise run test       # 运行 JVM 单测
```

直接调用 Gradle 用 `mise exec -- ./gradlew ...`；`mise run hooks` 安装 pre-commit（可选）。

## 原理

见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 许可证

[MIT](LICENSE) © 2026 works-on-my-laptop
