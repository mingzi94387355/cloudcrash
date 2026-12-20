package com.chapple.cloudcrash;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 配置文件：{@code config/cloudcrash.json}
 *
 * <p>字段跟 Forge 版 {@code cloudcrash-common.toml} 里的一一对应（名字都一样），
 * 只是从 TOML 换成了 JSON —— Fabric 这边没有 ForgeConfigSpec，就自己读写一个文件。</p>
 */
public final class CloudConfig {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();
    private static final String FILE_NAME = "cloudcrash.json";

    // ---------------------------------------------------------------
    // 配置字段（默认值和 Forge 版一致）
    // ---------------------------------------------------------------

    /** 总开关，false = 什么都不做。 */
    public boolean enable = true;
    /** 抬头多少度以上算“看到云朵”，默认 20。 */
    public int look_up_angle = 20;
    /** 报错后是否启动原神 / 打开浏览器。 */
    public boolean react_enable = true;
    /** 默认打开云原神网页；false = 启动本地原神。 */
    public boolean use_cloud = true;
    /** 先放歌几秒再打开云原神，免得 B 站被挤到后台不自动播放；0 = 不等待。 */
    public int video_delay = 4;
    /** 手动指定原神路径（目录或 exe），留空 = 自动查找。 */
    public String genshin_path = "";
    /** true = 优先启动启动器 launcher.exe。 */
    public boolean prefer_launcher = false;

    private static CloudConfig instance = new CloudConfig();
    private static boolean loaded = false;

    private CloudConfig() {
    }

    // ---------------------------------------------------------------
    // 读写
    // ---------------------------------------------------------------

    /** 读配置；文件不存在就写一份默认的出来；字段缺了就用默认值（Gson 会自动处理）。 */
    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        try {
            if (Files.isRegularFile(path)) {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                CloudConfig parsed = GSON.fromJson(json, CloudConfig.class);
                if (parsed != null) {
                    instance = parsed;
                }
                loaded = true;
                CloudCrash.LOGGER.info("[Cloud Crash] 已读取配置 {}", path);
            } else {
                Files.createDirectories(path.getParent());
                save(path);
                loaded = true;
                CloudCrash.LOGGER.info("[Cloud Crash] 没找到配置，已生成默认配置 {}", path);
            }
        } catch (Throwable t) {
            CloudCrash.LOGGER.warn("[Cloud Crash] 读取配置失败，先用默认值: {}", t.toString());
        }
    }

    private static void save(Path path) throws java.io.IOException {
        Files.writeString(path, GSON.toJson(instance), StandardCharsets.UTF_8);
    }

    // ---------------------------------------------------------------
    // 给代码用的取值方法
    // ---------------------------------------------------------------

    /** 总开关；还没加载配置时当作开着。 */
    public static boolean enabled() {
        return instance.enable;
    }

    /** 抬头多少度以上算看到云（限幅到 -90 ~ 90）。 */
    public static int lookUpAngle() {
        return Math.max(-90, Math.min(90, instance.look_up_angle));
    }

    /** 报错后要不要真的去启动原神 / 打开网页。 */
    public static boolean reactEnabled() {
        return instance.react_enable;
    }

    /** 默认打开云原神网页（true），还是启动本地原神（false）。 */
    public static boolean useCloud() {
        return instance.use_cloud;
    }

    /** 先放歌几秒再打开云原神（秒，限幅到 0 ~ 30）。 */
    public static int videoDelaySeconds() {
        return Math.max(0, Math.min(30, instance.video_delay));
    }

    /** 手动指定的原神路径，没填就是空串。 */
    public static String genshinPath() {
        return instance.genshin_path == null ? "" : instance.genshin_path;
    }

    /** 是否优先启动启动器。 */
    public static boolean preferLauncher() {
        return instance.prefer_launcher;
    }
}
