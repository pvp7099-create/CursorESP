package com.cursoresp;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class EspRenderer {
    private EspRenderer() {}

    public static void render(WorldRenderContext ctx) {
        CursorESPConfig cfg = CursorESPConfig.get();
        if (!cfg.enabled) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        Entity target = mc.targetedEntity;
        if (target == null || target.isInvisible() || target.isSpectator() || !target.isAlive()) return;

        MatrixStack matrices = ctx.matrices();
        VertexConsumerProvider consumers = ctx.consumers();
        if (matrices == null || consumers == null) return;

        float tickDelta = mc.getRenderTickCounter().getTickProgress(false);
        Vec3d cam = mc.gameRenderer.getCamera().getCameraPos();

        // Interpolated position -> smooth even at high FPS
        double x = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX());
        double y = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY());
        double z = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ());
        Box base = target.getBoundingBox().offset(x - target.getX(), y - target.getY(), z - target.getZ());

        // Size + pulse animation
        double time = System.nanoTime() / 1.0e9;
        double pulse = 1.0 + 0.03 * Math.sin(time * 4.0 * cfg.animationSpeed);
        double scale = cfg.size * pulse;
        double cx = (base.minX + base.maxX) / 2, cy = (base.minY + base.maxY) / 2, cz = (base.minZ + base.maxZ) / 2;
        double hx = (base.maxX - base.minX) / 2 * scale + 0.01;
        double hy = (base.maxY - base.minY) / 2 * scale + 0.01;
        double hz = (base.maxZ - base.minZ) / 2 * scale + 0.01;

        int rgb = cfg.rgb();
        float r = ((rgb >> 16) & 0xFF) / 255f;
        float g = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;

        VertexConsumer lines = consumers.getBuffer(RenderLayer.getLines());
        int layers = Math.max(1, Math.round(cfg.thickness));
        for (int i = 0; i < layers; i++) {
            double e = i * 0.006; // thickness = stacked, slightly expanded outlines (exact color, no tint)
            Box box = new Box(cx - hx - e, cy - hy - e, cz - hz - e, cx + hx + e, cy + hy + e, cz + hz + e)
                    .offset(-cam.x, -cam.y, -cam.z);
            VertexRendering.drawBox(matrices, lines, box, r, g, b, 1.0f);
        }
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(RenderLayer.getLines());
        }
    }
}
