package com.chapple.cloudcrash;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端每 tick 看一眼：是不是看到云了？
 */
@Mod.EventBusSubscriber(modid = cloudcrash.MOD_ID, value = Dist.CLIENT)
public final class CloudWatcher {

    /** 每 5 tick（0.25 秒）检查一次就够了。 */
    private static final int CHECK_INTERVAL_TICKS = 5;

    private static int cooldown;

    private CloudWatcher() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!CloudConfig.enabled()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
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

        String reason = CloudSight.check(minecraft);
        if (reason != null) {
            GenshinTakeover.takeOver(reason);
        }
    }
}
