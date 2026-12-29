# 青禾记账 · Android

离线记录日常收支，按月查看结余、分类和趋势。账本和照片保存在手机上，无需注册。支持 Android 10 及以上。

[下载 2.0 正式版 APK](https://github.com/fengshaw1/Qinghe-Ledger-Mobile/releases/download/v2.0/Qinghe-Ledger-Mobile-2.0.apk) · [SHA-256 校验文件](https://github.com/fengshaw1/Qinghe-Ledger-Mobile/releases/download/v2.0/Qinghe-Ledger-Mobile-2.0.apk.sha256) · [手机版主页](https://fengshaw1.github.io/Qinghe-Ledger-Mobile/) · [电脑版](https://fengshaw1.github.io/Qinghe-Ledger-Desktop/)

| 版本 | 获取方式 | 适合谁 |
| --- | --- | --- |
| **2.0 正式版** | [发布说明和安装包](https://github.com/fengshaw1/Qinghe-Ledger-Mobile/releases/tag/v2.0) | 使用新界面，可从 1.1.1–1.1.4 覆盖升级 |
| **1.1.4 正式版（旧版）** | [发布说明和安装包](https://github.com/fengshaw1/Qinghe-Ledger-Mobile/releases/tag/v1.1.4) | 继续使用旧界面 |
| **2.0 原生试用版** | [从主分支构建](#构建和测试) · [验收记录](验收记录.md) | 与正式版并存，体验或测试备份兼容性 |

升级到 2.0 前，请先在「我的 → 完整备份 ZIP」保存账本。2.0 沿用 1.1.1 起的包名和正式签名，可从 1.1.1–1.1.4 直接覆盖安装。使用 1.1.0 或更早版本时，请把备份保存在卸载后仍可访问的位置，验证能恢复后再迁移。**如果提示签名不匹配，请保留原应用，卸载会清除本地账本。**

## 2.0 原生版

2.0 基于 1.1.4 将界面重写为 Kotlin 和 Jetpack Compose，沿用 SQLite 账本、备份格式和电脑端只读协议。正式版保留包名 `cn.qinghe.ledger`、`qinghe` 链接协议和 1.1.1 起的正式签名，可直接覆盖升级。录入时金额始终可见，切换月份或筛选条件会丢弃旧分页结果。点统计图可回看对应的账单。

| 账单首页 | 快速录入 | 按日补记 | 支出热力图 |
| --- | --- | --- | --- |
| ![账单首页](docs/native-v2/saved.png) | ![录入支出](docs/native-v2/entry.png) | ![日历](docs/native-v2/calendar.png) | ![统计](docs/native-v2/stats.png) |

截图使用模拟数据。可在[手机版主页](https://fengshaw1.github.io/Qinghe-Ledger-Mobile/#native)查看大图。

试用版名为「青禾记账·2.0 试用」，包名 `cn.qinghe.ledger.v2preview`。可和正式版并存，两个应用分别保存账本、附件、主题及电脑授权。请保留正式版及其原始备份。

- 从底部「＋」开始，输入收入或支出，可选日期、分类、标签、照片和备注。点账单编辑或删除，删除后可撤销。日历的千、万等缩写为四舍五入，点日期查看精确值。
- 在账单顶部选择月份、搜索备注或组合筛选。点击眼睛隐藏金额。统计支持自选时段、热力图、分类占比、趋势和标签明细。
- 在「我的」管理分类和标签、切换主题、导入和导出。完整 ZIP 包含图片，CSV 只保留表格。文件未加密，请妥善保管。导入按账单 ID 判断重复，保留本机已有记录。
- 连接同一局域网后，在试用应用「我的 → 连接电脑」内扫码或粘贴电脑端生成的配对码。核对指纹和申请编号后在电脑上批准。电脑仅能在手机应用前台读取账单、统计及图片数量。正式版的 qinghe 链接仍由正式版处理。

## 构建和测试

需要 JDK 17、Android SDK Platform 35、Build Tools 34.0.0，以及 JAVA_HOME 与 ANDROID_HOME。项目使用 Gradle 8.9、Android Gradle Plugin 8.7.3、Kotlin 2.0.21 和 Compose BOM 2024.09.03。正常环境可用 Gradle Wrapper，首次构建和 Robolectric 运行需要下载依赖。

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File build.ps1 -Check
```

如已准备 Gradle 8.9、SDK、Gradle 和 Robolectric 缓存，可直接使用本地 Gradle。下面以 PowerShell 为例，按本机环境替换路径。`tooling/m2` 为可选的本地 Maven 仓库，需自行准备。只构建时可以移除 `-Check`。

```powershell
$env:JAVA_HOME = 'C:\Android\jdk-17.0.21.1+2'
$env:ANDROID_HOME = 'C:\Android\sdk'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$gradle = 'C:\Android\gradle-8.9\bin\gradle.bat'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File build.ps1 -Gradle $gradle -OfflineRepo tooling/m2 -Offline -Check
```

输出为 `build/preview/Qinghe-Ledger-Mobile-2.0-preview.apk` 及同名 .sha256。preview 禁止调试，使用本机 Android 测试证书。不同机器签名可能不同。release 保留正式包名 cn.qinghe.ledger，仓库和构建脚本不包含正式签名信息。构建脚本没有安装或发布步骤。

独立运行 SQLite、迁移、备份和配对协议回归需要 Java 17。可选的 -Link 使用 Node.js、ws 8.18.3 及 JDK keytool，在本机回环地址运行临时电脑端。

```powershell
npm.cmd install --prefix tests --ignore-scripts --no-save --no-package-lock --no-audit --no-fund ws@8.18.3
powershell.exe -NoProfile -ExecutionPolicy Bypass -File tests/check.ps1 -Link
```

## 维护入口

单一 app 模块，代码在 `app/src/main/java/cn/qinghe/ledger`。

| 文件 | 职责 |
| --- | --- |
| MainActivity.kt、Components.kt | 系统文件、相机和扫码结果，窗口、主题、弹窗及导航 |
| BookModel.kt、Models.kt | 状态、串行后台读写、分页请求校验、草稿和整分金额 |
| Book.kt、Editor.kt、Labels.kt | 账单、日历、录入、图片、分类标签 |
| Statistics.kt、SettingsPage.kt | 图表、备份、授权与电脑连接 |
| BookDb.java、Ledger.java | SQLite 版本 2、历史数据迁移、校验与聚合 |
| Transfers.java、Archive.java、Backup.java、ExchangeProvider.java | 图片处理、ZIP、CSV 和按 URI 授权分享 |
| AndroidDesk.java、DeskLink.java、DeskProtocol.java、DesktopReads.java、ScanActivity.java | 设备密钥、扫码与局域网只读协议 |

第三方许可随 assets 打包，Lucide 图标以 Android 矢量资源提供。app/libs 下旧版 Kotlin 标准库和注解仅供独立 Java 测试使用，Android 构建由 Gradle 解析 Kotlin 运行库。
