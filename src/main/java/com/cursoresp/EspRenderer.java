package com.cursoresp;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;

/** Draws a box around the targeted entity by projecting its bounding box onto the screen. */
public final class EspRenderer {
    private EspRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter counter) {
        CursorESPConfig cfg = CursorESPConfig.get();
        if (!cfg.enabled) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.currentScreen != null || mc.options.hudHidden) return;

        Entity target = mc.targetedEntity;
        if (target == null || target.isInvisible() || target.isSpectator() || !target.isAlive()) return;

        float td = counter.getTickProgress(false);

        // Camera (eye) position and angles, interpolated for smoothness
        double camX = MathHelper.lerp(td, mc.player.lastRenderX, mc.player.getX());
        double camY = MathHelper.lerp(td, mc.player.lastRenderY, mc.player.getY())
                + mc.player.getEyeHeight(mc.player.getPose());
        double camZ = MathHelper.lerp(td, mc.player.lastRenderZ, mc.player.getZ());
        double yaw = Math.toRadians(mc.player.getYaw(td));
        double pitch = Math.toRadians(mc.player.getPitch(td));

        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), ry = 0, rz = -Math.sin(yaw);
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;

        // Target box (interpolated) with size + pulse
        double x = MathHelper.lerp(td, target.lastRenderX, target.getX());
        double y = MathHelper.lerp(td, target.lastRenderY, target.getY());
        double z = MathHelper.lerp(td, target.lastRenderZ, target.getZ());
        Box b = target.getBoundingBox().offset(x - target.getX(), y - target.getY(), z - target.getZ());

        double time = System.nanoTime() / 1.0e9;
        double scale = cfg.size * (1.0 + 0.03 * Math.sin(time * 4.0 * cfg.animationSpeed));
        double cx = (b.minX + b.maxX) / 2, cy = (b.minY + b.maxY) / 2, cz = (b.minZ + b.maxZ) / 2;
        double hx = (b.maxX - b.minX) / 2 * scale, hy = (b.maxY - b.minY) / 2 * scale, hz = (b.maxZ - b.minZ) / 2 * scale;

        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        double tanHalf = Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0);
        double aspect = (double) sw / sh;

        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            double dx = cx + ((i & 1) == 0 ? -hx : hx) - camX;
            double dy = cy + ((i & 2) == 0 ? -hy : hy) - camY;
            double dz = cz + ((i & 4) == 0 ? -hz : hz) - camZ;
            double zc = dx * fx + dy * fy + dz * fz;
            if (zc < 0.05) return; // corner behind camera
            double xc = dx * rx + dy * ry + dz * rz;
            double yc = dx * ux + dy * uy + dz * uz;
            double sx = sw / 2.0 + (xc / (zc * tanHalf * aspect)) * sw / 2.0;
            double sy = sh / 2.0 - (yc / (zc * tanHalf)) * sh / 2.0;
            minX = Math.min(minX, sx); maxX = Math.max(maxX, sx);
            minY = Math.min(minY, sy); maxY = Math.max(maxY, sy);
        }

        int x0 = (int) Math.floor(minX), y0 = (int) Math.floor(minY);
        int x1 = (int) Math.ceil(maxX), y1 = (int) Math.ceil(maxY);
        int t = Math.max(1, Math.round(cfg.thickness));
        int color = 0xFF000000 | cfg.rgb(); // exact selected color

        ctx.fill(x0 - t, y0 - t, x1 + t, y0, color);      // top
        ctx.fill(x0 - t, y1, x1 + t, y1 + t, color);      // bottom
        ctx.fill(x0 - t, y0, x0, y1, color);              // left
        ctx.fill(x1, y0, x1 + t, y1, color);              // right
    }
}
