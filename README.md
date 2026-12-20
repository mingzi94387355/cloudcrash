# Cloud Crash（看到云朵就崩溃）· Fabric 1.21.1 版

> 这个分支是 **Fabric 1.21.1** 的移植版；`main` 分支是 Forge 1.20.1 原版。
> 玩法一模一样：你在游戏里**抬头看到云朵**的那一刻 —— 报错 "诶？云朵？哒哒哒哒哒，好想玩原神，云原神！当当当当当，看精彩纷纷，云原神！"
> （但游戏不关闭），同时用浏览器放 https://www.bilibili.com/video/BV1ic411D7xo/ ，
> 然后打开**云原神**：看到云，就去玩“云”原神。

**纯客户端**模组（`fabric.mod.json` 里 `"environment": "client"`，服务端不用装）。

## 完整流程

```
游戏启动（ClientModInitializer）
    └─ 读 config/cloudcrash.json（没有就生成一份默认的）
    └─ 默认打开云原神 → 跳过注册表查找，什么都不用找
    └─ use_cloud = false 且是 Windows → reg query 查注册表，找出本地原神安装路径并缓存

游戏里每 5 tick 看一眼（ClientTickEvents.END_CLIENT_TICK → CloudWatcher → CloudSight）
    └─ 云被画质选项关了？ → 不算
    └─ 当前维度没有云 / 没有天空（下界、末地）？ → 不算
    └─ 头顶看不到天（待在地洞、屋子里）？ → 不算
    └─ 抬头角度不够（默认 < 20°）？ → 不算
    └─ 视线被方块挡住了（山、树、屋顶、墙）？ → 不算
    └─ 都满足 → 就是看到云了！

看到云 → 抛出报错 "诶？云朵？哒哒哒哒哒，好想玩原神，云原神！当当当当当，看精彩纷纷，云原神！"：
      ├─ 崩溃报告写进 crash-reports/ 并打进日志
      ├─ 报错界面弹在屏幕上，**游戏继续运行**（不会关掉）
      ├─ 用浏览器打开 https://www.bilibili.com/video/BV1ic411D7xo/ 放首歌
      ├─ 等 video_delay 秒（默认 4）让视频先在前台播起来（不然会被挤到后台不自动播放）
      └─ 然后用浏览器打开 **云原神**
            https://ys.mihoyo.com/cloud/?utm_source=default#/
```

报错界面上有两个按钮：

- 左边 **原神，启动！** → 再打开一次云原神（或本地原神，看 `use_cloud`）；
- 右边 **崩溃游戏**（红字）→ 真的让游戏崩掉：抛异常，客户端写崩溃报告后退出。

## "看到云朵"是怎么判断的

原版的云不是方块，是云端高度（默认 y=192）那一层的贴图，所以没法真的去"碰撞"一朵云。
这里用几个条件近似，全部满足才算看到：

1. `options.getCloudsType() != OFF`（你没在画质里把云关掉）；
2. 当前维度有云、有天空（`world.getDimensionEffects().getCloudHeight()` 不是 NaN；下界末地不算）；
3. 眼睛在地表以上（用 `MOTION_BLOCKING` 高度图判断，不是待在地洞/屋子里）；
4. 视角俯仰角够大：
   - 人在云层下方（y <= 云端高度 + 4）→ **抬头** ≥ `look_up_angle`（默认 20°）；
   - 人在云层上方（y > 云端高度 + 4）→ **低头** ≥ `look_up_angle`（俯视脚下的云海）；
5. **视线没被挡住**：从眼睛沿着视线方向做一次射线检测（`world.raycast` + `RaycastContext.ShapeType.VISUAL`，
   水不算），打到云端高度那一层之前不能撞到任何方块。

判断逻辑 `CloudSight.seesCloud(pitch, cloudY, eyeY, angle)` 是纯函数，方便单独测；
射线部分在 `CloudSight.hasClearPathToClouds(...)`。

## 配置文件

`config/cloudcrash.json`（字段名和 Forge 版的 `cloudcrash-common.toml` 一一对应）：

```json
{
  "enable": true,
  "look_up_angle": 20,
  "react_enable": true,
  "use_cloud": true,
  "video_delay": 4,
  "genshin_path": "",
  "prefer_launcher": false
}
```

| 字段 | 作用 |
| --- | --- |
| `enable` | 总开关，false = 什么都不做 |
| `look_up_angle` | 抬头多少度以上算“看到云朵”（-90 ~ 90，默认 20） |
| `react_enable` | 报错后是否启动原神 / 打开浏览器 |
| `use_cloud` | 默认打开云原神网页；false = 启动本地原神 |
| `video_delay` | 先放歌几秒再打开云原神（0 ~ 30，默认 4） |
| `genshin_path` | 手动指定原神路径（目录或 exe），留空 = 自动查找 |
| `prefer_launcher` | true = 优先启动启动器 launcher.exe |

`use_cloud = false` 时才会去查本地原神（注册表 / `genshin_path`），并按"本体 → 启动器 → 下载页"的顺序来。

## 构建

需要 Java 21。

```bash
./gradlew build
# 产物：build/libs/cloudcrash-1.0.0-fabric1.21.1.jar
```

开发环境直接跑客户端：

```bash
./gradlew runClient
```

## 代码结构

| 文件 | 作用 |
| --- | --- |
| `CloudCrash.java` | 模组入口：加载配置 |
| `CloudCrashClient.java` | 客户端入口：注册 tick 监听、启动阶段查注册表 |
| `CloudConfig.java` | `config/cloudcrash.json` 的读写 |
| `CloudSight.java` | "算不算看到云"的判断（角度 + 射线遮挡） |
| `CloudWatcher.java` | 客户端 tick 里定期检查 |
| `GenshinTakeover.java` | 报错 → 放歌 → 打开云原神 |
| `GenshinLocator.java` | 注册表 / 常见目录查找原神，读“原神”快捷方式的启动参数 |
| `GenshinActions.java` | 打开浏览器、启动原神本体 / 启动器（含 UAC 提权兜底） |
| `ClientCrashPresenter.java` | 写 crash-reports、打日志、显示报错界面（**不关游戏**） |
| `GenshinCrashScreen.java` | 报错界面本体 |

## 免责声明

整活模组：它会**故意报错**并**打开原神**。请只在自己的整合包里用。
