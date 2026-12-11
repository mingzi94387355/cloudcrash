package com.chapple.cloudcrash;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 配置文件：{@code config/cloudcrash-common.toml}
 */
public final class CloudConfig {

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue ENABLE;
    private static final ForgeConfigSpec.IntValue LOOK_UP_ANGLE;
    private static final ForgeConfigSpec.BooleanValue REACT_ENABLE;
    private static final ForgeConfigSpec.BooleanValue USE_CLOUD;
    private static final ForgeConfigSpec.IntValue VIDEO_DELAY;
    private static final ForgeConfigSpec.ConfigValue<String> GENSHIN_PATH;
    private static final ForgeConfigSpec.BooleanValue PREFER_LAUNCHER;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("Cloud Crash 配置。").push("cloudcrash");

        ENABLE = builder
                .comment("总开关，false = 什么都不做。")
                .define("enable", true);

        LOOK_UP_ANGLE = builder
                .comment("抬头多少度以上算“看到云朵”，默认 20。")
                .defineInRange("look_up_angle", 20, -90, 90);

        REACT_ENABLE = builder
                .comment("报错后是否启动原神 / 打开浏览器。")
                .define("react_enable", true);

        USE_CLOUD = builder
                .comment("默认打开云原神网页；false = 启动本地原神。")
                .define("use_cloud", true);

        VIDEO_DELAY = builder
                .comment("先放歌几秒再打开云原神，免得 B 站被挤到后台不自动播放；0 = 不等待。")
                .defineInRange("video_delay", 4, 0, 30);

        GENSHIN_PATH = builder
                .comment("手动指定原神路径（目录或 exe），留空 = 自动查找。")
                .define("genshin_path", "");

        PREFER_LAUNCHER = builder
                .comment("true = 优先启动启动器 launcher.exe。")
                .define("prefer_launcher", false);

        builder.pop();

        SPEC = builder.build();
    }

    private CloudConfig() {
    }

    /** 总开关；配置文件还没加载时当作开着。 */
    public static boolean enabled() {
        try {
            return ENABLE.get();
        } catch (Throwable notLoadedYet) {
            return true;
        }
    }

    /** 抬头多少度以上算看到云。 */
    public static int lookUpAngle() {
        try {
            return LOOK_UP_ANGLE.get();
        } catch (Throwable notLoadedYet) {
            return 20;
        }
    }

    /** 报错后要不要真的去启动原神 / 打开网页。 */
    public static boolean reactEnabled() {
        try {
            return REACT_ENABLE.get();
        } catch (Throwable notLoadedYet) {
            return true;
        }
    }

    /** 默认打开云原神网页（true），还是启动本地原神（false）。 */
    public static boolean useCloud() {
        try {
            return USE_CLOUD.get();
        } catch (Throwable notLoadedYet) {
            return true;
        }
    }

    /** 先放歌几秒再打开云原神（秒）。 */
    public static int videoDelaySeconds() {
        try {
            return VIDEO_DELAY.get();
        } catch (Throwable notLoadedYet) {
            return 4;
        }
    }

    /** 手动指定的原神路径，没填就是空串。 */
    public static String genshinPath() {
        try {
            String value = GENSHIN_PATH.get();
            return value == null ? "" : value;
        } catch (Throwable notLoadedYet) {
            return "";
        }
    }

    /** 是否优先启动启动器。 */
    public static boolean preferLauncher() {
        try {
            return PREFER_LAUNCHER.get();
        } catch (Throwable notLoadedYet) {
            return false;
        }
    }
}
