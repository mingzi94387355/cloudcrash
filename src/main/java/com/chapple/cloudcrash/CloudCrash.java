package com.chapple.cloudcrash;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Cloud Crash —— 看到云朵就崩溃，然后原神，启动！（Fabric 1.21.1 版）
 *
 * <p>纯客户端模组（{@code fabric.mod.json} 里 {@code "environment": "client"}）。</p>
 *
 * <p>入口是 {@link CloudCrashClient}（client 入口点）；这里只负责加载配置。</p>
 */
public class CloudCrash implements ModInitializer {

    public static final String MOD_ID = "cloudcrash";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        CloudConfig.load();
    }
}
