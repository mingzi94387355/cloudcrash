package com.chapple.cloudcrash;

import net.minecraft.client.MinecraftClient;

/**
 * 客户端每 tick 看一眼：是不是看到云了？
 */
final class CloudWatcher {

    /** 每 5 tick（0.25 秒）检查一次就够了。 */
    private static final int CHECK_INTERVAL_TICKS = 5;

    private static int cooldown;

    private CloudWatcher() {
    }

    /** 由 {@code ClientTickEvents.END_CLIENT_TICK} 调用。 */
    static void onClientTick(MinecraftClient client) {
        if (!CloudConfig.enabled()) {
            return;
        }
        if (client.world == null || client.player == null) {
            return;
        }
        // 已经崩过了就别再看了
        if (GenshinTakeover.hasTakenOver()) {
            return;
        }

        if (--cooldown > 0) {
            return;
        }
        cooldown = CHECK_INTERVAL_TICKS;

        String reason = CloudSight.check(client);
        if (reason != null) {
            GenshinTakeover.takeOver(reason);
        }
    }
}
