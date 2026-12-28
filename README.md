# 青禾记账 · Android 2.0 试用

本分支从 1.1.4（de8bdb2）开始，使用 Kotlin 和 Jetpack Compose 绘制界面。可离线记账，无需登录。历史目录「预览」和「界面预览.png」保留 1.x 设计参考。新界面截图由 Android 测试生成，见 [验收记录](验收记录.md)。

## 本地试用

支持 Android 10 及以上。试用版名为「青禾记账·2.0 试用」，包名 `cn.qinghe.ledger.v2preview`。可和正式版并存，两个应用分别保存账本、附件、主题及电脑授权。请保留正式版及其原始备份。

- 从底部「＋」开始，输入收入或支出，可选日期、分类、标签、照片和备注。点账单编辑或删除，删除后可撤销。日历的千、万等缩写为四舍五入，点日期查看精确值。
- 在账单顶部选择月份、搜索备注或组合筛选。点击眼睛隐藏金额。统计支持自选时段、热力图、分类占比、趋势和标签明细。
- 在「我的」管理分类和标签、切换主题、导入和导出。完整 ZIP 包含图片，CSV 只保留表格。文件未加密，请妥善保管。导入按账单 ID 判断重复，保留本机已有记录。
- 连接同一局域网后，在试用应用「我的 → 连接电脑」内扫码或粘贴电脑端生成的配对码。核对指纹和申请编号后在电脑上批准。电脑仅能在手机应用前台读取账单、统计及图片数量。正式版的 qinghe 链接仍由正式版处理。

## 构建和测试

需要 JDK 17、Android SDK Platform 35、Build Tools 34.0.0，以及 JAVA_HOME 与 ANDROID_HOME。项目使用 Gradle 8.9、Android Gradle Plugin 8.7.3、Kotlin 2.0.21 和 Compose BOM 2024.09.03。正常环境可用 Gradle Wrapper，首次构建和 Robolectric 运行需要下载依赖。

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File build.ps1 -Check
```

本机已有 Gradle 8.9、SDK、Gradle 和 Robolectric 缓存以及可选的本地 Maven 仓库。以下是本次实测使用的离线路径，其他电脑按需替换。只构建时可以移除 -Check。

```powershell
$env:JAVA_HOME = 'C:\Android\jdk-17.0.21.1+2'
$env:ANDROID_HOME = 'C:\Android\sdk'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$gradle = "$HOME\.gradle\wrapper\dists\gradle-8.9-bin\78qddjpeqn5v6yec3xb8kv9ca\gradle-8.9\bin\gradle.bat"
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
