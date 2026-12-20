package com.chapple.cloudcrash;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.crash.CrashReport;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 看到云之后干的活：报错（游戏不关闭）+ 放歌 + 打开云原神。
 */
public final class GenshinTakeover {

    /** 崩溃报错台词。 */
    public static final String CRASH_MESSAGE = "诶？云朵？哒哒哒哒哒，好想玩原神，云原神！当当当当当，看精彩纷纷，云原神！";

    /** 报错时顺便放的那首歌。 */
    public static final String VIDEO_URL = "https://www.bilibili.com/video/BV1ic411D7xo/";

    /** 报错流程只跑一次。 */
    private static final AtomicBoolean FIRED = new AtomicBoolean(false);
    /** 启动阶段是否已经查过注册表。 */
    private static final AtomicBoolean PRELOOKUP_DONE = new AtomicBoolean(false);

    private static volatile Path genshinExe;

    private GenshinTakeover() {
    }

    // ------------------------------------------------------------------
    // 启动阶段：先找一下原神在哪
    // ------------------------------------------------------------------

    /** 在游戏启动阶段调用：Windows 环境就去注册表里查找原神路径。 */
    public static void lookupGenshinDuringStartup() {
        if (!GenshinLocator.isWindows()) {
            CloudCrash.LOGGER.info("[Cloud Crash] 当前不是 Windows 环境，跳过注册表查找");
            return;
        }
        if (!PRELOOKUP_DONE.compareAndSet(false, true)) {
            return;
        }
        try {
            Optional<Path> found = GenshinLocator.findGenshin();
            genshinExe = found.orElse(null);
            if (found.isPresent()) {
                CloudCrash.LOGGER.info("[Cloud Crash] 启动阶段注册表查找完成: {}", found.get());
            } else {
                CloudCrash.LOGGER.info("[Cloud Crash] 启动阶段注册表查找完成: 未找到原神");
            }
        } catch (Throwable t) {
            CloudCrash.LOGGER.error("[Cloud Crash] 注册表查找出错，稍后会再试一次", t);
            PRELOOKUP_DONE.set(false);
        }
    }

    /** 已缓存的原神路径（没找到过就再查一次）。 */
    public static Optional<Path> genshin() {
        Path cached = genshinExe;
        if (cached != null && Files.isRegularFile(cached)) {
            return Optional.of(cached);
        }
        if (!GenshinLocator.isWindows()) {
            return Optional.empty();
        }
        Optional<Path> found = GenshinLocator.findGenshin();
        genshinExe = found.orElse(null);
        return found;
    }

    // ------------------------------------------------------------------
    // 看到云了
    // ------------------------------------------------------------------

    /** 是不是已经报过错、启动过原神了（客户端 tick 里用来停止继续检测）。 */
    public static boolean hasTakenOver() {
        return FIRED.get();
    }

    /** 这个模组只在客户端跑（fabric.mod.json 里 environment = client）。 */
    private static boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT;
    }

    /**
     * 该崩了。
     *
     * <p>注意这里刻意不调用原版的崩溃退出：那样写完报告就退游戏，原神还没起来窗口就没了。
     * 所以自己写崩溃报告 + 自己显示界面，游戏保持运行。</p>
     */
    public static void takeOver(String reason) {
        if (!CloudConfig.enabled() || !isClient()) {
            return;
        }
        if (!FIRED.compareAndSet(false, true)) {
            return;
        }

        CloudCrash.LOGGER.error("================================================");
        CloudCrash.LOGGER.error("[Cloud Crash] {}", reason);
        CloudCrash.LOGGER.error("[Cloud Crash] {}", CRASH_MESSAGE);
        CloudCrash.LOGGER.error("================================================");

        RuntimeException error = new CloudCrashException(CRASH_MESSAGE + " （" + reason + "）");
        CrashReport report = CrashReport.create(error, "Cloud Crash");

        ClientCrashPresenter.present(report, reason);

        if (CloudConfig.reactEnabled()) {
            runAsync("Cloud Crash - react", GenshinTakeover::react);
        } else {
            CloudCrash.LOGGER.info("[Cloud Crash] react_enable = false，只报错，不做任何动作");
        }
    }

    /** 报错之后一起做的事：先用浏览器放首歌，等它真的播起来，再打开云原神。 */
    public static void react() {
        GenshinActions.openBrowser(VIDEO_URL);

        // 云原神也是浏览器标签页，紧跟着打开会把 B 站挤到后台，后台标签页不让自动播放 ——
        // 所以先让视频在“前台”播几秒，再去开云原神。
        int delay = CloudConfig.videoDelaySeconds();
        if (delay > 0) {
            CloudCrash.LOGGER.info("[Cloud Crash] 等 {} 秒让视频先播起来，再打开云原神", delay);
            try {
                Thread.sleep(delay * 1000L);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        }

        launchGenshinNow();
    }

    /**
     * 该打开什么。
     *
     * <p>默认（{@code use_cloud = true}）直接打开<b>云原神</b>网页 —— 看到云就去玩“云”原神。</p>
     *
     * <p>{@code use_cloud = false} 时才是老一套：非 Windows 打开云原神；
     * 只找到米哈游启动器就带原神参数启动它；找到游戏本体就启动本体；什么都没找到就打开官方下载页。</p>
     */
    public static void launchGenshinNow() {
        try {
            if (CloudConfig.useCloud()) {
                CloudCrash.LOGGER.info("[Cloud Crash] 默认打开云原神: {}", GenshinLocator.CLOUD_URL);
                GenshinActions.openBrowser(GenshinLocator.CLOUD_URL);
                return;
            }

            if (!GenshinLocator.isWindows()) {
                CloudCrash.LOGGER.info("[Cloud Crash] 非 Windows 环境 -> 打开云原神");
                GenshinActions.openBrowser(GenshinLocator.CLOUD_URL);
                return;
            }

            Optional<Path> found = genshin();
            if (found.isEmpty()) {
                CloudCrash.LOGGER.info("[Cloud Crash] 没找到原神安装路径 -> 打开原神下载页");
                GenshinActions.openBrowser(GenshinLocator.DOWNLOAD_URL);
                return;
            }

            Path path = found.get();
            if (GenshinLocator.isLauncher(path)) {
                GenshinActions.launchLauncher(path);
            } else {
                GenshinActions.launchGenshin(path);
            }
        } catch (Throwable t) {
            CloudCrash.LOGGER.error("[Cloud Crash] 打开原神/浏览器时出错", t);
        }
    }

    /** 丢到后台线程去跑，别卡住游戏主线程。 */
    public static void runAsync(String name, Runnable task) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }

    /** 崩溃用的异常，方便在崩溃报告里一眼认出来。 */
    public static class CloudCrashException extends RuntimeException {
        public CloudCrashException(String message) {
            super(message);
        }
    }
}
