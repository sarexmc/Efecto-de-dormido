package com.despertar;

import com.despertar.mixin.GameRendererAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

/** Estado y línea de tiempo de la secuencia de despertar (solo cliente). */
public final class Despertar {
    /** Las líneas de tiempo están escritas para 520 ticks; ESC las estira (1.5 -> 780 ticks = 39 s, cabe la voz de 34 s). */
    public static final float ESC = 1.5f;
    public static final int TOTAL = (int) (520 * ESC);

    // ---- Audio (sutil) ----
    public static final float VOL_VOZ = 0.60f;
    public static final float VOL_RESP = 0.50f;
    public static final float VOL_MUSICA = 0.50f;
    /** Zumbido de oídos: sube mientras todo está borroso y se apaga solo (~19 s). */
    public static final float VOL_ZUMBIDO = 0.45f;
    public static final int ZUMBIDO_TICK = 40;
    /** Tick en el que empieza la voz (la voz dura ~34 s = 686 ticks). */
    public static final int VOZ_TICK = 70;
    /** Ticks en los que suena la respiración. */
    public static final int[] RESP_TICKS = {12, 560};
    /** Subtítulos desactivados: la narración ya cuenta la historia. Pon true si quieres los textos del lang. */
    public static final boolean SUBTITULOS = false;

    public static boolean active = false;
    public static int ticks = 0;

    // Textos: claves en assets/despertar/lang/en_us.json  (despertar.texto.1 ... 5)
    public static final int[] TXT_START = {(int) (30 * ESC), (int) (140 * ESC), (int) (250 * ESC), (int) (340 * ESC), (int) (440 * ESC)};
    public static final int[] TXT_END = {(int) (115 * ESC), (int) (225 * ESC), (int) (330 * ESC), (int) (425 * ESC), (int) (510 * ESC)};
    /** Altura del texto en pantalla (0 = arriba, 1 = abajo). */
    public static final float TEXTO_Y = 0.82f;

    // ---- Líneas de tiempo: {tick, valor} (se suavizan solas entre puntos) ----
    // 1) Negro, acostada. 2) Entreabre los ojos con parpadeos. 3) Mira sus manos. 4) Mira a los lados. 5) Se levanta.
    private static final float[][] ABIERTO = {{0, 0}, {70, 0}, {85, .10f}, {100, .03f}, {118, .16f}, {138, .06f},
            {160, .24f}, {178, .09f}, {200, .28f}, {225, .40f}, {250, .48f}, {262, .10f}, {276, .55f}, {330, .62f},
            {344, .50f}, {356, .66f}, {410, .85f}, {450, 1f}, {TOTAL, 1f}};
    // Inclinación (negativo = mira arriba)
    private static final float[][] PITCH = {{0, -84}, {90, -82}, {200, -70}, {240, -45}, {290, -30}, {330, -24},
            {380, -14}, {440, -6}, {TOTAL, -6}};
    // Giro lateral relativo (grados): mira a los lados
    private static final float[][] YAW = {{0, 0}, {150, 0}, {200, 6}, {260, -4}, {320, -38}, {380, 32}, {430, -6},
            {470, 0}, {TOTAL, 0}};
    // 0 = acostada, 1 = de pie (0.28 = se incorpora ligeramente)
    private static final float[][] LEVANTAR = {{0, 0}, {25, 0}, {80, .28f}, {300, .30f}, {360, .55f}, {430, .85f},
            {490, 1f}, {TOTAL, 1f}};
    private static final float[][] MANO = {{0, 0}, {205, 0}, {245, 1}, {330, 1}, {370, 0}, {TOTAL, 0}};
    private static final float[][] TINTE = {{0, .55f}, {300, .45f}, {420, .15f}, {480, 0}, {TOTAL, 0}};
    private static final float[][] BLUR = {{0, 16}, {120, 14}, {230, 9}, {330, 5}, {400, 2.5f}, {470, 0}, {TOTAL, 0}};
    private static final float[][] LINEAS = {{0, 0}, {60, 1}, {360, .8f}, {450, 0}, {TOTAL, 0}};

    private static final float[] RADIOS = {1f, 2f, 3f, 4.5f, 6f, 8f, 10f, 12f, 14f, 16f};

    public static float abierto(float t) { return key(t, ABIERTO); }
    public static float pitch(float t) { return key(t, PITCH); }
    public static float yaw(float t) { return key(t, YAW); }
    public static float levantar(float t) { return key(t, LEVANTAR); }
    public static float mano(float t) { return key(t, MANO); }
    public static float tinte(float t) { return key(t, TINTE); }
    public static float lineas(float t) { return key(t, LINEAS); }

    public static float smooth(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }

    /** Progreso (0..1) del tramo final en el que la cámara vuelve a la inclinación real del jugador. */
    public static float fin(float t) { return smooth((t / ESC - 420f) / 100f); }

    private static float key(float t, float[][] k) {
        t = t / ESC; // pasa de ticks reales a unidades base
        if (t <= k[0][0]) return k[0][1];
        for (int i = 0; i < k.length - 1; i++) {
            if (t <= k[i + 1][0]) {
                float f = (t - k[i][0]) / (k[i + 1][0] - k[i][0]);
                return k[i][1] + (k[i + 1][1] - k[i][1]) * smooth(f);
            }
        }
        return k[k.length - 1][1];
    }

    // ---- Control ----
    private static int blurActual = -1;
    private static boolean blurFallo = false;

    public static void start(MinecraftClient mc) {
        if (active || mc.player == null) return;
        active = true;
        ticks = 0;
        blurActual = -1;
        mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.AMBIENT_UNDERWATER_ENTER, 0.6f, 0.5f));
        reproducir(mc, "musica", VOL_MUSICA);
    }

    public static void stop(MinecraftClient mc, boolean conSonido) {
        boolean estaba = active;
        active = false;
        if (blurActual > 0 && mc != null && mc.gameRenderer != null) {
            try { mc.gameRenderer.disablePostProcessor(); } catch (Throwable ignored) { }
        }
        blurActual = -1;
    }

    /** Reproduce un sonido propio del mod (assets/despertar/sounds/<nombre>.ogg). Si falta el archivo, no suena. */
    private static void reproducir(MinecraftClient mc, String nombre, float vol) {
        try {
            SoundEvent ev = SoundEvent.of(Identifier.of("despertar", nombre));
            mc.getSoundManager().play(PositionedSoundInstance.master(ev, 1.0f, vol));
        } catch (Throwable ignored) { }
    }

    public static void tick(MinecraftClient mc) {
        if (!active) return;
        if (mc.player == null || mc.world == null) {
            stop(mc, false);
            return;
        }
        ticks++;
        if (ticks < 340 && ticks % 38 == 1) {
            float vol = Math.max(0.1f, 0.6f - ticks / 600f);
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_WARDEN_HEARTBEAT, 1.0f, vol));
        }
        if (ticks == VOZ_TICK) reproducir(mc, "voz", VOL_VOZ);
        if (ticks == ZUMBIDO_TICK) reproducir(mc, "zumbido", VOL_ZUMBIDO);
        for (int rt : RESP_TICKS) {
            if (ticks == rt) reproducir(mc, "respiracion", VOL_RESP);
        }
        if (ticks == (int) (330 * ESC)) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.AMBIENT_UNDERWATER_EXIT, 0.8f, 0.4f));
        }
        actualizarBlur(mc);
        if (ticks >= TOTAL) stop(mc, true);
    }

    private static void actualizarBlur(MinecraftClient mc) {
        if (blurFallo) return;
        float r = key(ticks, BLUR);
        int nivel = 0;
        if (r >= 0.5f) {
            float mejor = Float.MAX_VALUE;
            for (int i = 0; i < RADIOS.length; i++) {
                float d = Math.abs(RADIOS[i] - r);
                if (d < mejor) { mejor = d; nivel = i + 1; }
            }
        }
        if (nivel == blurActual) return;
        blurActual = nivel;
        try {
            if (nivel == 0) {
                mc.gameRenderer.disablePostProcessor();
            } else {
                ((GameRendererAccessor) mc.gameRenderer)
                        .despertar$loadPostProcessor(Identifier.of("despertar", "shaders/post/despertar_blur_" + nivel + ".json"));
            }
        } catch (Throwable e) {
            blurFallo = true;
            System.err.println("[Despertar] No se pudo aplicar el desenfoque: " + e);
        }
    }
}
