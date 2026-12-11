package com.chapple.cloudcrash;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 判断“现在算不算看到云朵了”。
 *
 * <p>原版的云就是云端高度（默认 y=192）那一层的贴图，没有真正的云方块，
 * 所以这里用几个条件近似，<b>全部</b>满足才算看到：</p>
 * <ol>
 *   <li>玩家没把“云”这个画质选项关掉；</li>
 *   <li>当前维度有云（云端高度不是 NaN）并且有天空（下界、末地都不算）；</li>
 *   <li>眼睛在地表以上（不是在地洞、屋子里）；</li>
 *   <li>在云层下方时抬头角度够大（默认 20°），在云层上方时低头角度够大；</li>
 *   <li>从眼睛往云层打的射线没撞到方块（山、树、屋顶、墙都不会让你“看到”云）。</li>
 * </ol>
 */
public final class CloudSight {

    /** 原版的云是有厚度的：云端高度往上 4 格。 */
    private static final int CLOUD_THICKNESS = 4;

    /** 视线最多打这么远：抬头角度很小时云层在几百格开外，没必要真算那么远。 */
    private static final double MAX_RAY_LENGTH = 512.0;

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

        // 角度够了，再看视线有没有被方块挡住（山、树、屋顶、墙……）
        if (!hasClearPathToClouds(level, camera, eye, cloudY)) {
            return null;
        }

        if (eye.y > cloudY + CLOUD_THICKNESS) {
            return String.format("你低头看到了脚下的云海（俯角 %.0f°）", Math.abs(pitch));
        }
        return String.format("你抬头看到了云朵（仰角 %.0f°）", Math.abs(pitch));
    }

    /**
     * 从眼睛沿着视线方向打到云层，中途撞到方块就算视线被挡住了。
     *
     * <p>用 {@link ClipContext.Block#VISUAL}（看着会挡住的东西就算挡住），
     * 水之类的不算（{@link ClipContext.Fluid#NONE}）。</p>
     */
    static boolean hasClearPathToClouds(ClientLevel level, Entity camera, Vec3 eye, int cloudY) {
        // 人已经在云层里了（比如创造飞行贴着云层），那肯定看得见
        if (eye.y >= cloudY && eye.y <= cloudY + CLOUD_THICKNESS) {
            return true;
        }

        boolean aboveClouds = eye.y > cloudY + CLOUD_THICKNESS;
        double targetY = aboveClouds ? cloudY + CLOUD_THICKNESS : cloudY;

        Vec3 look = camera.getViewVector(1.0F);
        if (Math.abs(look.y) < 1.0E-4) {
            return false; // 平视，射线永远够不到云层
        }
        double distance = (targetY - eye.y) / look.y;
        if (distance <= 0.0) {
            return false; // 云层在背后
        }
        distance = Math.min(distance, MAX_RAY_LENGTH);

        Vec3 end = eye.add(look.scale(distance));
        BlockHitResult hit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, camera));
        return hit.getType() == HitResult.Type.MISS;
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
