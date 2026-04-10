package com.onyxclient.render;

import com.onyxclient.OnyxClientMod;
import com.onyxclient.config.OnyxConfig;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

public class RenderFeatures {

    private boolean wasFullbright = false;
    private double  savedGamma    = 1.0;

    public void tick(MinecraftClient mc) {
        OnyxConfig cfg = OnyxClientMod.config;

        // Fullbright — maksymalna gamma
        if (cfg.isEnabled("fullbright") && !wasFullbright) {
            if (mc.options != null) {
                savedGamma = mc.options.getGamma().getValue();
                mc.options.getGamma().setValue(100.0);
            }
            wasFullbright = true;
        } else if (!cfg.isEnabled("fullbright") && wasFullbright) {
            if (mc.options != null) mc.options.getGamma().setValue(savedGamma);
            wasFullbright = false;
        }
    }

    public void renderHud(DrawContext ctx) {
        OnyxConfig cfg = OnyxClientMod.config;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        // Poziom oświetlenia przy celowniku
        if (cfg.lightLevel && mc.crosshairTarget != null) {
            if (mc.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult bhr) {
                BlockPos pos = bhr.getBlockPos().up();
                int light = mc.world != null ? mc.world.getLightLevel(pos) : 0;
                int color = light >= 8 ? 0xff4ade80 : light >= 4 ? 0xfffbbf24 : 0xfff87171;
                int sx = mc.getWindow().getScaledWidth() / 2 + 8;
                int sy = mc.getWindow().getScaledHeight() / 2 - 4;
                ctx.drawTextWithShadow(mc.textRenderer, "Światło: " + light, sx, sy, color);
            }
        }
    }

    public void renderWorld(WorldRenderContext context) {
        OnyxConfig cfg = OnyxClientMod.config;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        var matrices = context.matrixStack();
        if (matrices == null) return;

        // ── CHUNK BORDERS ─────────────────────────────────────────────────────
        if (cfg.chunkBorders) {
            renderChunkBorders(context, mc, cfg, matrices);
        }
    }

    private void renderChunkBorders(WorldRenderContext context, MinecraftClient mc,
                                     OnyxConfig cfg,
                                     net.minecraft.client.util.math.MatrixStack matrices) {
        var camera = context.camera();
        double camX = camera.getPos().x;
        double camY = camera.getPos().y;
        double camZ = camera.getPos().z;

        int px = MathHelper.floor(mc.player.getX());
        int pz = MathHelper.floor(mc.player.getZ());
        int chunkX = (px >> 4) << 4;
        int chunkZ = (pz >> 4) << 4;

        matrices.push();
        matrices.translate(-camX, -camY, -camZ);

        var tessellator = Tessellator.getInstance();
        var buf = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

        int y1 = mc.world.getBottomY(), y2 = mc.world.getTopY();
        int r = 0x7c, g = 0x3a, b = 0xed;

        for (int cx = chunkX; cx <= chunkX + 16; cx += 16) {
            for (int cz = chunkZ; cz <= chunkZ + 16; cz += 16) {
                buf.vertex(matrices.peek().getPositionMatrix(), cx, y1, cz).color(r, g, b, 180);
                buf.vertex(matrices.peek().getPositionMatrix(), cx, y2, cz).color(r, g, b, 180);
            }
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());
        matrices.pop();
    }
}