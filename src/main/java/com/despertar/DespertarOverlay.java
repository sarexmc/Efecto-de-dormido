package com.despertar;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Dibuja párpados difuminados, tinte turquesa, líneas de luz y los textos. */
public final class DespertarOverlay {
    private static final int BLACK = 0xFF000000;
    private static final int CLEAR = 0x00000000;

    private static int argb(int a, int r, int g, int b) {
        return (Math.max(0, Math.min(255, a)) << 24) | (r << 16) | (g << 8) | b;
    }

    public static void render(DrawContext ctx, float partial) {
        float t = Despertar.ticks + partial;
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        float tinte = Despertar.tinte(t);
        if (tinte > 0.01f) ctx.fill(0, 0, w, h, argb((int) (tinte * 255), 0x1E, 0x8E, 0x9B));

        lineas(ctx, t, w, h);
        parpados(ctx, t, w, h);
        textos(ctx, t, w, h);

        RenderSystem.disableBlend();
    }

    /** Líneas curvas de luz que barren la pantalla, como en el video. */
    private static void lineas(DrawContext ctx, float t, int w, int h) {
        float la = Despertar.lineas(t);
        if (la < 0.02f) return;
        int n = 9;
        float cy = h / 2f;
        for (int i = 0; i < n; i++) {
            float x0 = (w * i / (float) n + t * 0.25f) % w;
            float curva = 0.10f + (i - 4) * 0.025f;
            int a = (int) (80 * la * (0.55f + 0.45f * (float) Math.sin(t * 0.05f + i * 1.7f)));
            if (a < 3) continue;
            int color = argb(a, 255, 255, 255);
            for (int y = 0; y < h; y += 2) {
                float dy = (y - cy) / h;
                int x = (int) (x0 + dy * w * 0.14f + dy * dy * w * curva);
                if (x < 0 || x >= w) continue;
                ctx.fill(x, y, x + 1, y + 2, color);
            }
        }
    }

    /** Elipse de visión con bordes difuminados; se abre como unos párpados. */
    private static void parpados(DrawContext ctx, float t, int w, int h) {
        float open = Despertar.abierto(t);
        if (open >= 0.995f) return;
        float cy = h / 2f;
        float a = w * 0.58f * (1f + 2f * open * open);
        float b = h * 0.5f * open * (1f + 1.5f * open * open);
        float soft = h * 0.09f;
        int step = 2;
        for (int x = 0; x < w; x += step) {
            int x2 = Math.min(w, x + step);
            float nx = (x + step / 2f - w / 2f) / a;
            float s = 1f - nx * nx;
            float half = s > 0 ? b * (float) Math.sqrt(s) : 0f;
            if (half < 1f) {
                ctx.fill(x, 0, x2, h, BLACK);
                continue;
            }
            float top = cy - half;
            float bot = cy + half;
            int t0 = clamp((int) (top - soft), h);
            int t1 = clamp((int) (top + soft * 0.6f), h);
            int b0 = clamp((int) (bot - soft * 0.6f), h);
            int b1 = clamp((int) (bot + soft), h);
            if (t0 > 0) ctx.fill(x, 0, x2, t0, BLACK);
            if (t1 > t0) ctx.fillGradient(x, t0, x2, t1, BLACK, CLEAR);
            if (b1 > b0) ctx.fillGradient(x, b0, x2, b1, CLEAR, BLACK);
            if (b1 < h) ctx.fill(x, b1, x2, h, BLACK);
        }
    }

    private static int clamp(int v, int h) { return Math.max(0, Math.min(h, v)); }

    private static void textos(DrawContext ctx, float t, int w, int h) {
        if (!Despertar.SUBTITULOS) return;
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        for (int i = 0; i < Despertar.TXT_START.length; i++) {
            float ini = Despertar.TXT_START[i];
            float fin = Despertar.TXT_END[i];
            if (t < ini || t > fin) continue;
            float alpha = Math.min(Despertar.smooth((t - ini) / 14f), Despertar.smooth((fin - t) / 14f));
            int a = (int) (alpha * 255);
            if (a < 8) continue;
            Text txt = Text.translatable("despertar.texto." + (i + 1)).formatted(Formatting.ITALIC);
            int tw = tr.getWidth(txt);
            float sc = Math.max(1.5f, Math.min(3f, h / 270f));
            sc = Math.min(sc, w * 0.9f / Math.max(1, tw));
            MatrixStack m = ctx.getMatrices();
            m.push();
            m.translate(w / 2f, h * Despertar.TEXTO_Y + (float) Math.sin(t * 0.08f) * 1.5f, 0f);
            m.scale(sc, sc, 1f);
            ctx.drawTextWithShadow(tr, txt, -tw / 2, -4, (a << 24) | 0xFFFFFF);
            m.pop();
        }
    }
}
