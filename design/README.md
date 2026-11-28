# design/

UI 规范与评审预览。**不参与构建、不作为数值来源**；视觉一律 Material 3 baseline，不写自定义颜色/字阶/形状。

| 路径 | 内容 |
|---|---|
| `LAYOUT.md` | 布局结构、状态矩阵、用到的 M3 组件（**唯一正文**） |
| `preview/index.html` | 评审预览：一个「场景」下拉覆盖全部组合，`?clean=1` 出干净截图，`?scene=<场景>` 直达 |
| `screenshots/` | 本地截图，**不入库**（每次改 UI 都会变，入库只让历史膨胀） |

流程：改 `preview/` → 评审 → 落 Compose → 截图 → 同步 `LAYOUT.md` 与预览 → 提交。
