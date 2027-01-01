# 小米手环 9 勿扰双向同步

**连接时双向同步，重连时以手环为准。** 这是基于小桥（@ANJAO2024）的「小米手环勿扰同步恢复」2.0 制作的个人适配补丁，当前版本为 **v2.1.5**。通过 LSPosed 加载到小米运动健康，支持手机和手环之间的普通勿扰开关同步。

## 下载安装

**[下载 v2.1.5 安装包（ZIP）](https://github.com/Pb-ctrl/miband9-dnd-sync/releases/download/v2.1.5/MiBand9-DND-v2.1.5.zip)** · [查看所有版本](https://github.com/Pb-ctrl/miband9-dnd-sync/releases)

请下载附件 **MiBand9-DND-v2.1.5.zip**。解压后点击 **DND-2.1.5.apk** 安装，按 [安装与配置](#安装与配置) 启用模块。包内附中文说明 INSTALL.txt 和 APK 校验文件 SHA256SUMS.txt。无需编译或另装原版模块。GitHub 自动生成的 Source code 压缩包仅含源码。

> 需要 Root 和 LSPosed。适配小米运动健康 3.59.2。使用 Android 调试签名，签名不同的同包名版本无法直接覆盖安装。

ZIP 的 SHA-256 为 `97863713961B16AF1585671ECBADA6AF61610F4677680BB888A352A9F2DF5019`。

## 同步规则

| 场景 | 预期行为 |
| --- | --- |
| 已连接，在手机上开启或关闭勿扰 | 手环跟随手机 |
| 已连接，在手环上开启或关闭勿扰 | 手机跟随手环 |
| 重连时手机开、手环关 | 手机关闭勿扰 |
| 重连时手机关、手环开 | 手机开启勿扰 |
| 无法读取手环状态，或返回定时、未知模式 | 跳过本次状态覆盖，保留手环设置 |

例如，手机留在家里，出门后在手环上开启勿扰。回来重新连接时，即使手机是关闭状态，也会跟随手环开启。断连期间无需判断两端谁最后操作。

重连后约 1.3 秒发起第一次读取，未收到明确回复时最多再试一次。模块区分“允许同步”和“手环当前正在勿扰”。正常连接期间按事件触发，不定时轮询手环。设置页显示上一次重连的读取结果，不能当作手环实时状态。

## 已验证环境

| 项目 | 版本或配置 |
| --- | --- |
| 手机与手环 | REDMI K80、小米手环 9 |
| 系统 | HyperOS 4.0.3.0，Android 17 |
| 小米运动健康 | 3.59.2，包名 `com.mi.health` |
| 框架 | KernelSU、LSPosed 2.2.3，API 102 |
| 补丁模块 | `local.dnd.k80`，目标 SDK 34 |

代码依赖小米运动健康的内部类和方法，部分兼容逻辑只在 3.59.2 启用。其他版本、机型和手环需要单独验证。升级小米运动健康前建议保存可用版本和构建产物。

## 安装与配置

1. 在已 Root 并配置 LSPosed 的手机上解压 ZIP，点击安装 DND-2.1.5.apk。保留原版时，请先在 LSPosed 中停用原版，避免两个版本重复处理事件。
2. 启用「手环勿扰·自动恢复」，作用域只选 **小米运动健康**。
3. 在系统设置里允许小米运动健康和补丁模块管理勿扰。澎湃 OS 上还需允许补丁模块后台自启动，否则模块进程退出后，系统可能跳过手环发来的关闭请求。
4. 重启小米运动健康，等待手环连接，在手环设备设置里打开「勿扰模式同步」。打开模块设置页，确认两个进程已加载，设备进程显示 6/6。
5. 分别在手机和手环上开、关一次勿扰，每次等待几秒，核对另一端的实际状态。

**权限影响**　当手环请求关闭而手机仍处于普通勿扰时，模块会尝试关闭手机的手动勿扰，可能影响正在生效的定时规则。没有针对“仅限闹钟”和“完全静音”实现强制关闭。若要停用补丁，在 LSPosed 中关闭模块，撤销其勿扰管理和后台自启动权限，再重启小米运动健康。

## 从源码构建

使用 Windows、PowerShell 7、JDK 17、Python 3、Apktool 3.0.3、Android SDK Platform 35 和 Build Tools 35.0.0。确保 `java`、`javac`、`jar`、`python` 均可用。构建脚本使用本机默认 Android 调试签名，请先确认本地已有对应的调试密钥库。不同签名的构建无法直接覆盖安装。

在全新的工作副本中，将原版模块 **2.0** 放到 `work/top.anjao2024.xp2fuckmi.apk`。从仓库根目录运行下面的命令，将工具路径换成本机路径。

```powershell
$tool = 'C:\Tools\apktool_3.0.3.jar'
$bt = 'C:\Android\Sdk\build-tools\35.0.0'
Set-Location .\work\v215
.\prepare.ps1
```

输出为 `outputs/DND-2.1.5.apk`。脚本会在 `work/module` 解包原版、应用补丁并重新签名。若该目录已经存在，请另用全新副本构建。不要提交解包目录、密钥或签名产物。

## 实现与测试

- [BandFirst.java](work/v215/BandFirst.java) 负责重连保护、读取手环状态和复核手机状态。
- [PhoneSync.java](work/v215/PhoneSync.java) 和 [Recovery.java](work/v215/Recovery.java) 处理普通勿扰发送、连接事件及有限重试。
- [BandHook.java](work/v215/BandHook.java) 和 [BandReceiver.java](work/v215/BandReceiver.java) 处理手环请求、来源校验及手机端补写。
- [Flow.java](work/v215/Flow.java) 协调主进程和设备进程，减少重复发送和回传。
- [Probe.java](work/v215/Probe.java) 和 [Journal.java](work/v215/Journal.java) 提供状态回执和本地日志。

构建后可在同一个 PowerShell 窗口的 `work/v215` 目录运行去重逻辑测试。

```powershell
$android = Join-Path $bt '..\..\platforms\android-35\android.jar'
javac -cp "classes;$android" -d tests FlowTest.java
java -cp "classes;tests;$android" local.dnd.FlowTest
```

v2.1.5 实机验证通过重启小米运动健康、在重新连接前切换手机勿扰构造了两组状态冲突。两次都读到了实体手环返回的状态，手机分别跟随开启和关闭。尚未验证长时间离开蓝牙范围后的自然重连、所有定时模式和长期耗电。

## 排查不同步

点击模块状态标题刷新，再点说明文字查看最近日志。先看设备是否连接、是否读到手环状态，再检查是否有“重连复核”或“反向同步复核”。“设置读取成功”只表示读取到了同步设置，不能证明手环已经切换。

日志位于小米运动健康的私有目录 `/data/user/0/com.mi.health/no_backup/`，文件名沿用 `dnd211-*.log`。两个进程各保留当前和上一份文件，合计约 256 KiB。模块不会主动上传日志。

在已授权 Root 的设备上，可通过 ADB 实时查看两个进程的记录。

```powershell
adb shell "su -c 'cd /data/user/0/com.mi.health/no_backup && tail -f dnd211-main.log dnd211-device.log'"
```

反馈问题时，请提供系统及应用版本、操作方向、重连前后两端状态和脱敏后的相关日志片段。请勿公开完整手机日志、账号、设备标识或签名材料。
