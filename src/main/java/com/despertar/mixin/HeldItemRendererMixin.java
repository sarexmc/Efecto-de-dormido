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

        // Mano izquierda: vanilla no la dibuja vacía, la dibujamos nosotros mientras mira sus manos
        if (hand == Hand.OFF_HAND) {
            if (item.isEmpty() && a > 0.02f) {
                matrices.push();
                transformar(matrices, t, a, -1f);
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
        transformar(matrices, t, a, 1f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void despertar$despues(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress,
                                   ItemStack item, float equip, MatrixStack matrices, VertexConsumerProvider vcp, int light,
                                   CallbackInfo ci) {
        if (!Despertar.active) return;
        float t = Despertar.ticks + tickDelta;
        if (hand == Hand.MAIN_HAND && item.isEmpty() && t >= INICIO_MANOS) matrices.pop();
    }

    /** lado: 1 = derecha, -1 = izquierda. Sube la mano al centro de la pantalla con un temblor suave. */
    private static void transformar(MatrixStack m, float t, float a, float lado) {
        float temblor = (float) Math.sin(t * 0.45f + (lado > 0 ? 0f : 1.3f)) * 0.005f * a;
        float flex = (float) Math.sin(t * 0.14f + (lado > 0 ? 0f : 2f)) * 4f * a;
        m.translate(-0.50f * a * lado + temblor, 0.38f * a + temblor, 0.12f * a);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((-10f * a + flex) * lado));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-12f * a + flex * 0.5f));
    }
}
