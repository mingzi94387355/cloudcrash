# Cloud Crash（看到云朵就崩溃）

一个纯客户端的 Minecraft Forge 1.20.1 模组：

> 你在游戏里**抬头看到云朵**的那一刻 —— 游戏里直接报错 "诶？云朵？哒哒哒哒哒，好想玩原神，云原神！当当当当当，看精彩纷纷，云原神！"
> （但游戏不关闭），同时用浏览器放 https://www.bilibili.com/video/BV1ic411D7xo/ ，
> 然后打开**云原神**：看到云，就去玩“云”原神。

（`mods.toml` 里 `clientSideOnly=true`，专用服务端根本不加载它。）

## 完整流程

```
游戏启动阶段 (FMLCommonSetupEvent)
    └─ 默认打开云原神 → 跳过注册表查找，什么都不用找
    └─ use_cloud = false 且是 Windows → reg query 查注册表，找出本地原神安装路径并缓存
                                       （HKCU\Software\miHoYo\HYP\1_1\hk4e_cn → GameInstallPath 等）

游戏里每 5 tick 看一眼（CloudWatcher → CloudSight）
    └─ 云被画质选项关了？ → 不算
    └─ 当前维度没有云 / 没有天空（下界、末地）？ → 不算
    └─ 头顶看不到天（待在地洞、屋子里）？ → 不算
    └─ 抬头角度不够（默认 < 20°）？ → 不算
    └─ 都满足 → 就是看到云了！

看到云 → 抛出报错 "诶？云朵？哒哒哒哒哒，好想玩原神，云原神！当当当当当，看精彩纷纷，云原神！"：
      ├─ 崩溃报告写进 crash-reports/ 并打进日志
      ├─ 报错界面弹在屏幕上，**游戏继续运行**（不会关掉）
      ├─ 用浏览器打开 https://www.bilibili.com/video/BV1ic411D7xo/ 放首歌
      ├─ 等 `video_delay` 秒（默认 4）让视频先在前台播起来
      └─ 然后用浏览器打开 **云原神**
            https://ys.mihoyo.com/cloud/?utm_source=default#/
```

> 为什么要等这几秒：云原神也是浏览器标签页，紧挨着打开会把 B 站标签挤到后台，
> 而后台标签页是不允许自动播放的 —— 先让它在前台播起来，再开云原神就不会没声音了。
> 网速慢的话把 `video_delay` 调大（比如 8），不想等就填 `0`。

把配置里的 `use_cloud` 改成 `false` 才是老一套（启动本地原神）：

```
      └─ 不是 Windows → 用浏览器打开 云原神
      └─ 是 Windows
            ├─ 什么都没找到 → 用浏览器打开 原神下载页
            │     https://ys-api.mihoyo.com/event/download_porter/link/ys_cn/official/pc_backup322
            ├─ 只找到米哈游启动器 → 带原神参数启动启动器
            │     launcher.exe --game=hk4e_cn
            └─ 找到游戏本体 → 启动原神（YuanShen.exe / GenshinImpact.exe）
```

## "看到云朵"是怎么判断的

原版的云不是方块，是云端高度（默认 y=192）那一层的贴图，所以没法真的去"碰撞"一朵云。
这里用几个几何条件近似，全部满足才算看到：

1. `options.getCloudsType() != OFF`（你没在画质里把云关掉）；
2. 当前维度有云、有天空（`level.effects().getCloudHeight()` 不是 NaN；下界末地不算）；
3. 眼睛在地表以上（用 `MOTION_BLOCKING` 高度图判断，不是待在地洞/屋子里）；
4. 视角俯仰角够大：
   - 人在云层下方（y <= 云端高度 + 4）→ **抬头** ≥ `look_up_angle`（默认 20°）；
   - 人在云层上方（y > 云端高度 + 4）→ **低头** ≥ `look_up_angle`（俯视脚下的云海）；
5. **视线没被挡住**：从眼睛沿着视线方向做一次射线检测（`Level.clip` + `ClipContext.Block.VISUAL`，
   水不算），打到云端高度那一层之前不能撞到任何方块 —— 面前有山、树、屋顶、墙的时候不会弹窗。

判断逻辑 `CloudSight.seesCloud(pitch, cloudY, eyeY, angle)` 是纯函数，方便单独测；
射线部分在 `CloudSight.hasClearPathToClouds(...)`，用的是原版 `level.clip`（跟准星选中方块同一套逻辑）。

### 为什么不用 `Minecraft.crash()`

1.20.1 里 `Minecraft.crash(report)` 写完报告就 `ServerLifecycleHooks.handleExit(-1)`；
在 tick 里裸抛异常也一样 —— `Minecraft.run()` 会接住再走 `crash()`。
想要"报错但游戏不关"，只能自己写报告 + 自己显示界面，见 `ClientCrashPresenter` / `GenshinCrashScreen`。

## 配置文件

`config/cloudcrash-common.toml`：

```toml
[cloudcrash]
	#总开关，false = 什么都不做。
	enable = true
	#抬头多少度以上算“看到云朵”，默认 20。
	look_up_angle = 20
	#报错后是否启动原神 / 打开浏览器。
	react_enable = true
	#默认打开云原神网页；false = 启动本地原神。
	use_cloud = true
	#先放歌几秒再打开云原神，免得 B 站被挤到后台不自动播放；0 = 不等待。
	video_delay = 4
	#手动指定原神路径（目录或 exe），留空 = 自动查找。
	genshin_path = ""
	#true = 优先启动启动器 launcher.exe。
	prefer_launcher = false
```

`look_up_angle` 的取值范围是 -90 ~ 90。填 0 就是"只要视角在水平线以上就崩"，
填负数（比如 -10）就是"什么都不做也会崩"，方便测试。

`video_delay` 的取值范围是 0 ~ 30 秒。网速慢、B 站还在转圈就被挤到后台的话调大一点。

`use_cloud = false` 时才会去查本地原神（注册表 / `genshin_path`），并按"本体 → 启动器 → 下载页"的顺序来。

## 构建 / 运行

```bash
./gradlew build
# 产物：build/libs/cloudcrash-1.0.0-forge1.20.1.jar
```

开发环境直接跑客户端：

```bash
./gradlew runClient
```

## 代码结构

| 文件 | 作用 |
| --- | --- |
| `cloudcrash.java` | 主类：注册配置、启动阶段查注册表 |
| `CloudConfig.java` | 配置文件（触发角度、开关等） |
| `CloudSight.java` | "算不算看到云"的判断 |
| `CloudWatcher.java` | 客户端 tick 里定期检查 |
| `GenshinTakeover.java` | 报错 → 放歌 → 启动原神 |
| `GenshinLocator.java` | 注册表 / 常见目录查找原神，读“原神”快捷方式的启动参数 |
| `GenshinActions.java` | 用浏览器打开网址、启动原神本体 / 启动器（含 UAC 提权兜底） |
| `ClientCrashPresenter.java` | 写 crash-reports、打日志、显示报错界面（**不关游戏**） |
| `GenshinCrashScreen.java` | 报错界面本体 |

## 免责声明

整活模组：它会**故意报错**并**启动原神**。请只在自己的整合包里用。
