package com.armorswapperx.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import org.joml.Matrix4f;

/**
 * Shared Sword Art Online (Aincrad) visual primitives and UI sound helper.
 */
public final class SaoUiRenderer {
    // Signature Aincrad frosted pearl-glass & charcoal-slate palette
    public static final int PANEL_TOP = 0xE6F6F8FC;
    public static final int PANEL_BOT = 0xDDE0E6EE;
    public static final int PANEL_GLASS_SUBTLE = 0xB8F0F4F9;

    public static final int HEADER_TOP = 0xEE353D49;
    public static final int HEADER_BOT = 0xEE222831;

    public static final int STAGE_TOP = 0xC81A222E;
    public static final int STAGE_BOT = 0xD4111822;

    public static final int SLOT_BG = 0xC8252C37;
    public static final int SLOT_BG_FILLED = 0xD4313B49;
    public static final int SLOT_BORDER_DARK = 0xCC161B22;
    public static final int SLOT_BORDER_LIGHT = 0x709AA8BA;

    public static final int BORDER_SLATE = 0xB04A5568;
    public static final int BORDER_WHITE = 0xD8FFFFFF;
    public static final int DIVIDER = 0x554A5568;

    // Signature SAO Amber Gold (selected/active/hover)
    public static final int GOLD = 0xFFEBAA1E;
    public static final int GOLD_LIGHT = 0xFFFFD86B;
    public static final int GOLD_TOP = 0xFFF7C948;
    public static final int GOLD_BOT = 0xFFD9900B;
    public static final int GOLD_DARK = 0xFFA66B05;
    public static final int GOLD_GLOW = 0x4CEBAA1E;

    // Signature SAO Crystal Cyan (orbital rings, accents)
    public static final int CYAN = 0xFF3CC5D8;
    public static final int CYAN_LIGHT = 0xFF8BEAF5;
    public static final int CYAN_SOFT = 0x663CC5D8;
    public static final int CYAN_GLOW = 0x2A3CC5D8;

    // Text
    public static final int TEXT_DARK = 0xFF1F2730;
    public static final int TEXT_MUTED = 0xFF5A6778;
    public static final int TEXT_LIGHT = 0xFFF5F8FC;
    public static final int TEXT_LIGHT_MUTED = 0xFFB8C4D4;

    // SAO HP/Status bar colors
    public static final int HP_GREEN = 0xFF5DD62C;
    public static final int HP_GREEN_LIGHT = 0xFF91F060;
    public static final int HP_YELLOW = 0xFFF5B700;
    public static final int HP_RED = 0xFFE53935;
    public static final int HP_RED_SOFT = 0xCC8F1F1F;

    private SaoUiRenderer() {
    }

    public static void playUiSound(SoundEvent sound, float pitch, float volume) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
        }
    }

    public static float easeOutCubic(float t) {
        float clamped = Math.max(0.0F, Math.min(1.0F, t));
        float inv = 1.0F - clamped;
        return 1.0F - inv * inv * inv;
    }

    public static int withAlpha(int argb, float alphaScale) {
        int a = (argb >>> 24) & 0xFF;
        int scaled = Math.max(0, Math.min(255, Math.round(a * alphaScale)));
        return (scaled << 24) | (argb & 0x00FFFFFF);
    }

    public static int lerpColor(int a, int b, float t) {
        float c = Math.max(0.0F, Math.min(1.0F, t));
        int aa = (a >>> 24) & 0xFF;
        int ar = (a >>> 16) & 0xFF;
        int ag = (a >>> 8) & 0xFF;
        int ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF;
        int br = (b >>> 16) & 0xFF;
        int bg = (b >>> 8) & 0xFF;
        int bb = b & 0xFF;
        return (Math.round(aa + (ba - aa) * c) << 24)
                | (Math.round(ar + (br - ar) * c) << 16)
                | (Math.round(ag + (bg - ag) * c) << 8)
                | Math.round(ab + (bb - ab) * c);
    }

    public static void drawBorder(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y + 1, x + 1, y + height - 1, color);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    public static void drawFrostedPanel(GuiGraphics graphics, int x, int y, int width, int height, float alpha, boolean goldAccent) {
        if (width <= 2 || height <= 2) {
            return;
        }
        // Subtle outer drop shadow
        graphics.fill(x + 2, y + 2, x + width + 2, y + height + 2, withAlpha(0x38081018, alpha));
        if (goldAccent) {
            drawBorder(graphics, x - 1, y - 1, width + 2, height + 2, withAlpha(GOLD_GLOW, alpha));
        }

        // Translucent frosted glass body
        graphics.fillGradient(x, y, x + width, y + height, withAlpha(PANEL_TOP, alpha), withAlpha(PANEL_BOT, alpha));
        // Subtle top glass sheen band
        int sheenH = Math.max(4, Math.min(18, height / 4));
        graphics.fillGradient(x + 1, y + 1, x + width - 1, y + 1 + sheenH, withAlpha(0x55FFFFFF, alpha), withAlpha(0x00FFFFFF, alpha));

        // Crisp inner bevel & outer border
        drawBorder(graphics, x + 1, y + 1, width - 2, height - 2, withAlpha(BORDER_WHITE, alpha));
        drawBorder(graphics, x, y, width, height, withAlpha(goldAccent ? GOLD : BORDER_SLATE, alpha));
    }

    public static void drawDarkStage(GuiGraphics graphics, int x, int y, int width, int height, float alpha, boolean activeGlow) {
        graphics.fill(x + 2, y + 2, x + width + 2, y + height + 2, withAlpha(0x4405080D, alpha));
        graphics.fillGradient(x, y, x + width, y + height, withAlpha(STAGE_TOP, alpha), withAlpha(STAGE_BOT, alpha));

        // Subtle holographic scanlines
        int lineColor = withAlpha(0x0E9CEEFF, alpha);
        for (int sy = y + 3; sy < y + height - 2; sy += 4) {
            graphics.fill(x + 1, sy, x + width - 1, sy + 1, lineColor);
        }

        drawBorder(graphics, x, y, width, height, withAlpha(activeGlow ? GOLD : CYAN_SOFT, alpha));
        drawCornerBrackets(graphics, x - 1, y - 1, width + 2, height + 2, 7, 2, withAlpha(activeGlow ? GOLD_LIGHT : CYAN_LIGHT, alpha));
    }

    public static void drawDarkHeader(GuiGraphics graphics, int x, int y, int width, int height, float alpha, int accentColor) {
        graphics.fillGradient(x, y, x + width, y + height, withAlpha(HEADER_TOP, alpha), withAlpha(HEADER_BOT, alpha));
        graphics.fill(x, y, x + width, y + 1, withAlpha(0x55FFFFFF, alpha));
        graphics.fill(x, y + height - 2, x + width, y + height, withAlpha(accentColor, alpha));
        // Small glowing left accent bar
        graphics.fill(x, y, x + 3, y + height, withAlpha(accentColor, alpha));
    }

    public static void drawLoadoutCard(
            GuiGraphics graphics,
            int x,
            int y,
            int width,
            int height,
            float alpha,
            boolean hovered,
            boolean active,
            boolean blocked
    ) {
        // Soft drop shadow
        graphics.fill(x + 2, y + 2, x + width + 2, y + height + 2, withAlpha(0x36080D14, alpha));

        if (hovered && !blocked) {
            // Signature SAO amber-gold highlight card
            drawBorder(graphics, x - 1, y - 1, width + 2, height + 2, withAlpha(GOLD_GLOW, alpha));
            graphics.fillGradient(x, y, x + width, y + height, withAlpha(GOLD_TOP, alpha), withAlpha(GOLD_BOT, alpha));
            graphics.fillGradient(x + 1, y + 1, x + width - 1, y + Math.max(4, height / 3),
                    withAlpha(0x55FFFFFF, alpha), withAlpha(0x00FFFFFF, alpha));
            drawBorder(graphics, x, y, width, height, withAlpha(GOLD_LIGHT, alpha));
            graphics.fill(x, y, x + 4, y + height, withAlpha(0xFFFFFFFF, alpha));
        } else if (hovered && blocked) {
            graphics.fillGradient(x, y, x + width, y + height, withAlpha(0xE6A93333, alpha), withAlpha(0xE6781C1C, alpha));
            drawBorder(graphics, x, y, width, height, withAlpha(HP_RED, alpha));
            graphics.fill(x, y, x + 4, y + height, withAlpha(0xFFFF8A80, alpha));
        } else {
            // Translucent frosted white/pearl card
            graphics.fillGradient(x, y, x + width, y + height, withAlpha(PANEL_TOP, alpha), withAlpha(PANEL_BOT, alpha));
            graphics.fillGradient(x + 1, y + 1, x + width - 1, y + Math.max(4, height / 3),
                    withAlpha(0x55FFFFFF, alpha), withAlpha(0x00FFFFFF, alpha));
            drawBorder(graphics, x + 1, y + 1, width - 2, height - 2, withAlpha(BORDER_WHITE, alpha));
            drawBorder(graphics, x, y, width, height, withAlpha(active ? GOLD : BORDER_SLATE, alpha));
            if (active) {
                // Active amber strip on the left edge
                graphics.fill(x, y, x + 4, y + height, withAlpha(GOLD, alpha));
                drawBorder(graphics, x - 1, y - 1, width + 2, height + 2, withAlpha(GOLD_GLOW, alpha));
            } else {
                graphics.fill(x, y, x + 3, y + height, withAlpha(blocked ? HP_RED_SOFT : CYAN, alpha));
            }
        }
    }

    public static void drawGlassButton(
            GuiGraphics graphics,
            int x,
            int y,
            int width,
            int height,
            float alpha,
            boolean hovered,
            boolean enabled
    ) {
        graphics.fill(x + 1, y + 1, x + width + 1, y + height + 1, withAlpha(0x30080D14, alpha));
        if (!enabled) {
            graphics.fillGradient(x, y, x + width, y + height, withAlpha(0xBB4A5360, alpha), withAlpha(0xBB363D47, alpha));
            drawBorder(graphics, x, y, width, height, withAlpha(0xAA252A32, alpha));
            return;
        }
        if (hovered) {
            graphics.fillGradient(x, y, x + width, y + height, withAlpha(GOLD_TOP, alpha), withAlpha(GOLD_BOT, alpha));
            drawBorder(graphics, x, y, width, height, withAlpha(GOLD_LIGHT, alpha));
        } else {
            graphics.fillGradient(x, y, x + width, y + height, withAlpha(0xE82E3642, alpha), withAlpha(0xE8212730, alpha));
            graphics.fill(x + 1, y + 1, x + width - 1, y + 2, withAlpha(0x33FFFFFF, alpha));
            drawBorder(graphics, x, y, width, height, withAlpha(0xAA8896A8, alpha));
        }
    }

    public static void drawCircleDialogButton(
            GuiGraphics graphics,
            int x,
            int y,
            int width,
            int height,
            float alpha,
            boolean hovered,
            boolean positive
    ) {
        int top = hovered ? (positive ? GOLD_TOP : 0xFFE86666) : (positive ? 0xE8F8FAFD : 0xE8EEF2F6);
        int bot = hovered ? (positive ? GOLD_BOT : 0xFFC53939) : (positive ? 0xE8DFE6EE : 0xE8D3DCE6);
        int border = hovered ? (positive ? GOLD_LIGHT : 0xFFFF9B9B) : (positive ? CYAN : BORDER_SLATE);
        graphics.fillGradient(x, y, x + width, y + height, withAlpha(top, alpha), withAlpha(bot, alpha));
        drawBorder(graphics, x, y, width, height, withAlpha(border, alpha));
        graphics.fill(x, y, x + 3, y + height, withAlpha(positive ? (hovered ? 0xFFFFFFFF : CYAN) : (hovered ? 0xFFFFFFFF : HP_RED), alpha));
    }

    public static void drawSlotFrame(GuiGraphics graphics, int x, int y, int size, boolean filled, boolean locked) {
        int bg = locked ? 0xB83A2F1C : (filled ? SLOT_BG_FILLED : SLOT_BG);
        int border = locked ? GOLD_DARK : SLOT_BORDER_DARK;
        graphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, border);
        graphics.fill(x, y, x + size, y + size, bg);
        graphics.fill(x, y + size - 1, x + size, y + size, locked ? withAlpha(GOLD, 0.45F) : SLOT_BORDER_LIGHT);
        graphics.fill(x + size - 1, y, x + size, y + size, locked ? withAlpha(GOLD, 0.35F) : SLOT_BORDER_LIGHT);
    }

    public static void drawCornerBrackets(GuiGraphics graphics, int x, int y, int width, int height, int len, int thick, int color) {
        // Top-left
        graphics.fill(x, y, x + len, y + thick, color);
        graphics.fill(x, y, x + thick, y + len, color);
        // Top-right
        graphics.fill(x + width - len, y, x + width, y + thick, color);
        graphics.fill(x + width - thick, y, x + width, y + len, color);
        // Bottom-left
        graphics.fill(x, y + height - thick, x + len, y + height, color);
        graphics.fill(x, y + height - len, x + thick, y + height, color);
        // Bottom-right
        graphics.fill(x + width - len, y + height - thick, x + width, y + height, color);
        graphics.fill(x + width - thick, y + height - len, x + width, y + height, color);
    }

    public static void drawDurabilityBar(GuiGraphics graphics, int x, int y, int width, int height, int remaining, int max) {
        if (max <= 0) {
            return;
        }
        float ratio = Math.max(0.0F, Math.min(1.0F, (float) remaining / (float) max));
        int fillW = Math.round(width * ratio);
        int color = ratio > 0.5F ? HP_GREEN : (ratio > 0.2F ? HP_YELLOW : HP_RED);
        graphics.fill(x, y, x + width, y + height, 0xCC181E26);
        if (fillW > 0) {
            graphics.fill(x, y, x + fillW, y + height, color);
            if (height >= 3) {
                graphics.fill(x, y, x + fillW, y + 1, withAlpha(0xFFFFFFFF, 0.35F));
            }
        }
    }

    public static void drawStatBar(GuiGraphics graphics, int x, int y, int width, int height, float baseRatio, float newRatio, int baseColor) {
        float b = Math.max(0.0F, Math.min(1.0F, baseRatio));
        float n = Math.max(0.0F, Math.min(1.0F, newRatio));
        graphics.fill(x, y, x + width, y + height, 0xCC222A35);
        drawBorder(graphics, x - 1, y - 1, width + 2, height + 2, 0x884F5D70);
        int baseW = Math.round(width * b);
        int newW = Math.round(width * n);

        if (newW >= baseW) {
            if (baseW > 0) {
                graphics.fill(x, y, x + baseW, y + height, baseColor);
            }
            if (newW > baseW) {
                graphics.fill(x + baseW, y, x + newW, y + height, HP_GREEN);
            }
        } else {
            if (newW > 0) {
                graphics.fill(x, y, x + newW, y + height, baseColor);
            }
            graphics.fill(x + newW, y, x + baseW, y + height, HP_RED);
        }
        // Subtle glossy top highlight across bar
        if (Math.max(baseW, newW) > 0 && height >= 3) {
            graphics.fill(x, y, x + Math.max(baseW, newW), y + 1, 0x55FFFFFF);
        }
    }

    public static void drawFilledCircle(GuiGraphics graphics, float cx, float cy, float radius, int segments, int color) {
        float a = ((color >>> 24) & 0xFF) / 255.0F;
        float r = ((color >>> 16) & 0xFF) / 255.0F;
        float g = ((color >>> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        if (a <= 0.004F) {
            return;
        }
        Matrix4f matrix = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        builder.vertex(matrix, cx, cy, 0.0F).color(r, g, b, a).endVertex();
        for (int i = 0; i <= segments; ++i) {
            double angle = (Math.PI * 2.0 * i) / segments;
            builder.vertex(matrix, cx + (float) Math.cos(angle) * radius, cy + (float) Math.sin(angle) * radius, 0.0F)
                    .color(r, g, b, a).endVertex();
        }
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
    }

    public static void drawRingArc(
            GuiGraphics graphics,
            float cx,
            float cy,
            float innerRadius,
            float outerRadius,
            float startRad,
            float endRad,
            int segments,
            int color
    ) {
        float a = ((color >>> 24) & 0xFF) / 255.0F;
        float r = ((color >>> 16) & 0xFF) / 255.0F;
        float g = ((color >>> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        if (a <= 0.004F || segments <= 0) {
            return;
        }
        Matrix4f matrix = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i <= segments; ++i) {
            float t = (float) i / (float) segments;
            double angle = startRad + (endRad - startRad) * t;
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            builder.vertex(matrix, cx + cos * outerRadius, cy + sin * outerRadius, 0.0F).color(r, g, b, a).endVertex();
            builder.vertex(matrix, cx + cos * innerRadius, cy + sin * innerRadius, 0.0F).color(r, g, b, a).endVertex();
        }
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
    }

    public static void drawDiamond(GuiGraphics graphics, float cx, float cy, float halfSize, int color) {
        float a = ((color >>> 24) & 0xFF) / 255.0F;
        float r = ((color >>> 16) & 0xFF) / 255.0F;
        float g = ((color >>> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        if (a <= 0.004F) {
            return;
        }
        Matrix4f matrix = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        builder.vertex(matrix, cx, cy - halfSize, 0.0F).color(r, g, b, a).endVertex();
        builder.vertex(matrix, cx + halfSize, cy, 0.0F).color(r, g, b, a).endVertex();
        builder.vertex(matrix, cx, cy + halfSize, 0.0F).color(r, g, b, a).endVertex();

        builder.vertex(matrix, cx, cy - halfSize, 0.0F).color(r, g, b, a).endVertex();
        builder.vertex(matrix, cx, cy + halfSize, 0.0F).color(r, g, b, a).endVertex();
        builder.vertex(matrix, cx - halfSize, cy, 0.0F).color(r, g, b, a).endVertex();
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
    }

    public static void drawThickLine(GuiGraphics graphics, float x1, float y1, float x2, float y2, float thickness, int color) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.001F) {
            return;
        }
        float nx = -dy / len * (thickness * 0.5F);
        float ny = dx / len * (thickness * 0.5F);

        float a = ((color >>> 24) & 0xFF) / 255.0F;
        float r = ((color >>> 16) & 0xFF) / 255.0F;
        float g = ((color >>> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        Matrix4f matrix = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        builder.vertex(matrix, x1 + nx, y1 + ny, 0.0F).color(r, g, b, a).endVertex();
        builder.vertex(matrix, x2 + nx, y2 + ny, 0.0F).color(r, g, b, a).endVertex();
        builder.vertex(matrix, x2 - nx, y2 - ny, 0.0F).color(r, g, b, a).endVertex();

        builder.vertex(matrix, x1 + nx, y1 + ny, 0.0F).color(r, g, b, a).endVertex();
        builder.vertex(matrix, x2 - nx, y2 - ny, 0.0F).color(r, g, b, a).endVertex();
        builder.vertex(matrix, x1 - nx, y1 - ny, 0.0F).color(r, g, b, a).endVertex();
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
    }

    /**
     * Draws an iconic Aincrad rotating double orbital ring with dashed segments and diamond ticks.
     */
    public static void drawOrbitalHalo(GuiGraphics graphics, float cx, float cy, float radius, float timeSeconds, float alpha, boolean activeGold) {
        int primary = withAlpha(activeGold ? GOLD : CYAN, 0.72F * alpha);
        int soft = withAlpha(activeGold ? GOLD_LIGHT : CYAN_LIGHT, 0.35F * alpha);

        // Soft glowing backdrop circle
        drawFilledCircle(graphics, cx, cy, radius * 0.92F, 48, withAlpha(activeGold ? 0x18EBAA1E : 0x183CC5D8, alpha));

        // Outer segmented rotating arcs
        float spin1 = timeSeconds * 0.45F;
        for (int i = 0; i < 3; ++i) {
            float start = spin1 + i * (float) (Math.PI * 2.0 / 3.0);
            drawRingArc(graphics, cx, cy, radius - 2.0F, radius, start, start + 1.45F, 24, primary);
        }

        // Inner counter-rotating thin ring
        float spin2 = -timeSeconds * 0.75F;
        for (int i = 0; i < 4; ++i) {
            float start = spin2 + i * (float) (Math.PI * 0.5);
            drawRingArc(graphics, cx, cy, radius - 8.5F, radius - 7.0F, start, start + 0.95F, 16, soft);
        }

        // Subtle complete hairline ring
        drawRingArc(graphics, cx, cy, radius - 12.0F, radius - 11.2F, 0.0F, (float) (Math.PI * 2.0), 48, withAlpha(0x38FFFFFF, alpha));

        // 4 small diamond ticks orbiting the outer ring
        for (int i = 0; i < 4; ++i) {
            double ang = spin1 * 0.6F + i * (Math.PI * 0.5);
            float dx = cx + (float) Math.cos(ang) * (radius + 3.5F);
            float dy = cy + (float) Math.sin(ang) * (radius + 3.5F);
            drawDiamond(graphics, dx, dy, 2.5F, withAlpha(activeGold ? GOLD_LIGHT : CYAN_LIGHT, 0.85F * alpha));
        }
    }

    /**
     * Draws a circular Aincrad-style medallion badge behind an armor icon or set number.
     */
    public static void drawMedallion(GuiGraphics graphics, float cx, float cy, float radius, float alpha, boolean highlighted, boolean active) {
        int bg = highlighted ? withAlpha(0xEE2B333E, alpha) : withAlpha(0xE82A3340, alpha);
        int rim = highlighted ? withAlpha(0xFFFFFFFF, alpha) : (active ? withAlpha(GOLD, alpha) : withAlpha(CYAN, alpha));
        drawFilledCircle(graphics, cx, cy, radius, 24, bg);
        drawRingArc(graphics, cx, cy, radius - 1.6F, radius, 0.0F, (float) (Math.PI * 2.0), 28, rim);
        if (active && !highlighted) {
            drawRingArc(graphics, cx, cy, radius + 1.0F, radius + 2.2F, -1.0F, 1.0F, 12, withAlpha(GOLD_LIGHT, 0.7F * alpha));
            drawRingArc(graphics, cx, cy, radius + 1.0F, radius + 2.2F, (float) Math.PI - 1.0F, (float) Math.PI + 1.0F, 12, withAlpha(GOLD_LIGHT, 0.7F * alpha));
        }
    }
}
