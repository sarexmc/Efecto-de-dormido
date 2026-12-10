package com.despertar.mixin;

import com.despertar.Despertar;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    private static final float INICIO_MANOS = 200f * Despertar.ESC;

    @Shadow
    protected abstract void renderArmHoldingItem(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                                                 float equipProgress, float swingProgress, Arm arm);

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void despertar$antes(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress,
                                 ItemStack item, float equip, MatrixStack matrices, VertexConsumerProvider vcp, int light,
                                 CallbackInfo ci) {
        if (!Despertar.active) return;
        float t = Despertar.ticks + tickDelta;
        float a = Despertar.mano(t);
        float c = Despertar.gatear(t);

        // Mano izquierda: vanilla no la dibuja vacía, la dibujamos nosotros (mirando las manos y gateando)
        if (hand == Hand.OFF_HAND) {
            if (item.isEmpty() && Math.max(a, c) > 0.02f) {
                matrices.push();
                transformar(matrices, t, a, c, -1f);
                this.renderArmHoldingItem(matrices, vcp, light, 0f, 0f, Arm.LEFT);
                matrices.pop();
            }
            ci.cancel();
            return;
        }
        // Mano derecha: oculta hasta que "las mire", y sin items
        if (!item.isEmpty() || t < INICIO_MANOS) {
            ci.cancel();
            return;
        }
        matrices.push();
        transformar(matrices, t, a, c, 1f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void despertar$despues(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress,
                                   ItemStack item, float equip, MatrixStack matrices, VertexConsumerProvider vcp, int light,
                                   CallbackInfo ci) {
        if (!Despertar.active) return;
        float t = Despertar.ticks + tickDelta;
        if (hand == Hand.MAIN_HAND && item.isEmpty() && t >= INICIO_MANOS) matrices.pop();
    }

    private static float lerp(float a, float b, float f) { return a + (b - a) * f; }

    /**
     * lado: 1 = derecha, -1 = izquierda.
     * a = mano levantada frente a la cara, c = gateo (brazos estirados al frente, alternando).
     * Todos los números son ajustables.
     */
    private static void transformar(MatrixStack m, float t, float a, float c, float lado) {
        // 1) mano frente a la cara, con temblor y dedos moviéndose
        float temblor = (float) Math.sin(t * 0.45f + (lado > 0 ? 0f : 1.3f)) * 0.005f * a;
        float flex = (float) Math.sin(t * 0.14f + (lado > 0 ? 0f : 2f)) * 4f * a;
        float rx = -0.50f * a * lado + temblor;
        float ry = 0.38f * a + temblor;
        float rz = 0.12f * a;
        float rotZ = (-10f * a + flex) * lado;
        float rotX = -12f * a + flex * 0.5f;

        // 2) gateo: un brazo se estira al frente mientras el otro tira hacia atrás
        float fase = (t - Despertar.CRAWL_INICIO) * (float) (2 * Math.PI) / Despertar.CRAWL_CICLO + (lado > 0 ? 0f : (float) Math.PI);
        float r = ((float) Math.sin(fase) + 1f) * 0.5f; // 1 = estirado, 0 = recogido
        float cx = -0.38f * lado;
        float cy = 0.02f - 0.16f * (1f - r);
        float cz = -0.55f * r + 0.10f * (1f - r);
        float cRotX = -28f * r + 8f * (1f - r);
        float cRotZ = -4f * lado;

        m.translate(lerp(rx, cx, c), lerp(ry, cy, c), lerp(rz, cz, c));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(lerp(rotZ, cRotZ, c)));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(lerp(rotX, cRotX, c)));
    }
}
