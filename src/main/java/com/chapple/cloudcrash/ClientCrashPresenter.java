package com.chapple.cloudcrash;

import net.minecraft.util.crash.CrashReport;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.crash.ReportType;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 客户端专用：把报错显示出来，但**不关闭游戏**。
 *
 * <p>为什么不能直接抛异常 / 走原版崩溃：那会把游戏关掉，原神还没起来窗口就没了。
 * 所以这里自己写报告、自己显示报错界面。</p>
 */
final class ClientCrashPresenter {

    /** 和原版 crash-reports 文件名一个格式。 */
    private static final DateTimeFormatter FILE_NAME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss");

    private ClientCrashPresenter() {
    }

    /** 落盘崩溃报告 + 打日志 + 把报错摆到屏幕上（游戏继续运行）。 */
    static void present(CrashReport report, String reason) {
        MinecraftClient client = MinecraftClient.getInstance();
        saveReport(client, report);
        CloudCrash.LOGGER.error("[Cloud Crash] 崩溃报告如下：\n{}", report.asString(ReportType.MINECRAFT_CRASH_REPORT));

        GenshinCrashScreen screen = new GenshinCrashScreen(reason);
        client.execute(() -> client.setScreen(screen));
    }

    private static void saveReport(MinecraftClient client, CrashReport report) {
        try {
            Path directory = client.runDirectory.toPath().resolve("crash-reports");
            Files.createDirectories(directory);
            Path file = directory.resolve("crash-" + LocalDateTime.now().format(FILE_NAME) + "-client.txt");
            Files.writeString(file, report.asString(ReportType.MINECRAFT_CRASH_REPORT));
            CloudCrash.LOGGER.error("[Cloud Crash] 崩溃报告已保存到 {}", file.toAbsolutePath());
        } catch (Throwable t) {
            CloudCrash.LOGGER.warn("[Cloud Crash] 保存崩溃报告失败", t);
        }
    }
}
