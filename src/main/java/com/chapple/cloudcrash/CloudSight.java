package com.chapple.cloudcrash;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;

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
    public static String check(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world == null || client.player == null) {
            return null;
        }
        // 玩家自己把云关了，那就别打扰他
        if (client.options.getCloudRenderModeValue() == CloudRenderMode.OFF) {
            return null;
        }
        // 没有云的维度（下界、末地）直接跳过
        float cloudHeight = world.getDimensionEffects().getCloudsHeight();
        if (Float.isNaN(cloudHeight) || !world.getDimension().hasSkyLight()) {
            return null;
        }

        Entity camera = client.cameraEntity != null ? client.cameraEntity : client.player;
        Vec3d eye = camera.getEyePos();

        // 头顶得是露天的：眼睛在地表以上才算
        int surface = world.getTopY(Heightmap.Type.MOTION_BLOCKING,
                MathHelper.floor(eye.x), MathHelper.floor(eye.z));
        if (eye.y < surface) {
            return null;
        }

        int cloudY = Math.round(cloudHeight);
        float pitch = camera.getPitch();
        if (!seesCloud(pitch, cloudY, eye.y, CloudConfig.lookUpAngle())) {
            return null;
        }

        // 角度够了，再看视线有没有被方块挡住（山、树、屋顶、墙……）
        if (!hasClearPathToClouds(world, camera, eye, cloudY)) {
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
     * <p>用 {@link RaycastContext.ShapeType#VISUAL}（看着会挡住的东西就算挡住），
     * 水之类的不算（{@link RaycastContext.FluidHandling#NONE}）。</p>
     */
    static boolean hasClearPathToClouds(ClientWorld world, Entity camera, Vec3d eye, int cloudY) {
        // 人已经在云层里了（比如创造飞行贴着云层），那肯定看得见
        if (eye.y >= cloudY && eye.y <= cloudY + CLOUD_THICKNESS) {
            return true;
        }

        boolean aboveClouds = eye.y > cloudY + CLOUD_THICKNESS;
        double targetY = aboveClouds ? cloudY + CLOUD_THICKNESS : cloudY;

        Vec3d look = camera.getRotationVec(1.0F);
        if (Math.abs(look.y) < 1.0E-4) {
            return false; // 平视，射线永远够不到云层
        }
        double distance = (targetY - eye.y) / look.y;
        if (distance <= 0.0) {
            return false; // 云层在背后
        }
        distance = Math.min(distance, MAX_RAY_LENGTH);

        Vec3d end = eye.add(look.multiply(distance));
        BlockHitResult hit = world.raycast(new RaycastContext(
                eye, end, RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, camera));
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
