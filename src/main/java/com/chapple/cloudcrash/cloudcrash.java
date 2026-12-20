package com.chapple.cloudcrash;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Cloud Crash —— 看到云朵就崩溃，然后原神，启动！
 *
 * <p>纯客户端模组（{@code mods.toml} 里 {@code clientSideOnly=true}）。</p>
 *
 * <p>流程：</p>
 * <ol>
 *   <li>游戏启动阶段（{@link FMLCommonSetupEvent}）：Windows 环境去注册表里查找原神安装路径。</li>
 *   <li>客户端每 tick 看一眼玩家是不是真的看到了云（{@link CloudSight}）——
 *       在露天的地方抬头看天，且没把"云"这个画质选项关掉。</li>
 *   <li>看到了 -&gt; 报错 "诶？云朵？哒哒哒哒哒，好想玩原神，云原神！当当当当当，看精彩纷纷，云原神！"（游戏不关闭）+ 放歌 + 原神，启动！</li>
 * </ol>
 */
@Mod(cloudcrash.MOD_ID)
public class cloudcrash {

    public static final String MOD_ID = "cloudcrash";
    private static final Logger LOGGER = LogUtils.getLogger();

    public cloudcrash(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        // 配置文件：config/cloudcrash-common.toml
        context.registerConfig(ModConfig.Type.COMMON, CloudConfig.SPEC, "cloudcrash-common.toml");

        modEventBus.addListener(this::commonSetup);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        if (FMLEnvironment.dist.isDedicatedServer()) {
            LOGGER.info("[Cloud Crash] 这是专用服务端，什么都不用做（纯客户端模组）");
            return;
        }
        if (CloudConfig.useCloud()) {
            // 默认打开的是云原神网页，那就没必要去注册表里找本地原神了
            LOGGER.info("[Cloud Crash] 默认打开云原神，跳过本地原神查找");
            return;
        }
        GenshinTakeover.lookupGenshinDuringStartup();
    }
}
