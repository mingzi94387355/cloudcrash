package com.chapple.cloudcrash;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * 判断“现在算不算看到云朵了”。
 *
 * <p>原版的云就是云端高度（默认 y=192）那一层的贴图，没有真正的云方块，
 * 所以这里用几个条件近似，全部满足才算看到：</p>
 * <ol>
 *   <li>玩家没把“云”这个画质选项关掉；</li>
 *   <li>当前维度有云（云端高度不是 NaN）并且有天空（下界、末地都不算）；</li>
 *   <li>眼睛在地表以上（不是在地洞、屋子里）；</li>
 *   <li>在云层下方时抬头角度够大（默认 20°），在云层上方时低头角度够大。</li>
 * </ol>
 */
public final class CloudSight {

    /** 原版的云是有厚度的：云端高度往上 4 格。 */
    private static final int CLOUD_THICKNESS = 4;

    private CloudSight() {
    }

    /** 看到云就返回一句给人看的理由，没看到返回 {@code null}。只该在客户端主线程调用。 */
    public static String check(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return null;
        }
        // 玩家自己把云关了，那就别打扰他
        if (minecraft.options.getCloudsType() == CloudStatus.OFF) {
            return null;
        }
        // 没有云的维度（下界、末地）直接跳过
        float cloudHeight = level.effects().getCloudHeight();
        if (Float.isNaN(cloudHeight) || !level.dimensionType().hasSkyLight()) {
            return null;
        }

        Entity camera = minecraft.getCameraEntity() != null ? minecraft.getCameraEntity() : minecraft.player;
        Vec3 eye = camera.getEyePosition();

        // 头顶得是露天的：眼睛在地表以上才算
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(eye.x), Mth.floor(eye.z));
        if (eye.y < surface) {
            return null;
        }

        int cloudY = Math.round(cloudHeight);
        float pitch = camera.getViewXRot(1.0F);
        if (!seesCloud(pitch, cloudY, eye.y, CloudConfig.lookUpAngle())) {
            return null;
        }

        if (eye.y > cloudY + CLOUD_THICKNESS) {
            return String.format("你低头看到了脚下的云海（俯角 %.0f°）", Math.abs(pitch));
        }
        return String.format("你抬头看到了云朵（仰角 %.0f°）", Math.abs(pitch));
    }

    /**
     * 纯逻辑，方便单独测：
     * 人在云层下方时抬头角度够大就算看到；人在云层上方时低头角度够大也算看到。
     *
     * @param pitch  视角俯仰角（负数 = 抬头，正数 = 低头）
     * @param cloudY 云层所在高度
     * @param eyeY   眼睛高度
     * @param angle  配置里的触发角度
     */
    public static boolean seesCloud(float pitch, int cloudY, double eyeY, int angle) {
        if (eyeY > cloudY + CLOUD_THICKNESS) {
            // 人在云层上方：往下看
            return pitch >= angle;
        }
        // 人在云层下方：往上看
        return -pitch >= angle;
    }
}
