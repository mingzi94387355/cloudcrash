package com.chapple.cloudcrash;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/**
 * 客户端入口：注册 tick 监听；不是云原神模式的话，启动阶段顺便找一下本地原神在哪。
 */
public class CloudCrashClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        CloudConfig.load();

        if (CloudConfig.useCloud()) {
            // 默认打开的是云原神网页，那就没必要去注册表里找本地原神了
            CloudCrash.LOGGER.info("[Cloud Crash] 默认打开云原神，跳过本地原神查找");
        } else {
            GenshinTakeover.lookupGenshinDuringStartup();
        }

        ClientTickEvents.END_CLIENT_TICK.register(CloudWatcher::onClientTick);
        CloudCrash.LOGGER.info("[Cloud Crash] 已加载（Fabric 1.21.1），抬头看天就行");
    }
}
