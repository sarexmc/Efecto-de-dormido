package com.despertar.mixin;

import com.despertar.Despertar;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow public abstract Vec3d getPos();

    @Inject(method = "update", at = @At("TAIL"))
    private void despertar$update(BlockView area, Entity focused, boolean thirdPerson, boolean inverse, float tickDelta, CallbackInfo ci) {
        if (!Despertar.active || thirdPerson || focused == null) return;
        float t = Despertar.ticks + tickDelta;

        float realPitch = focused.getPitch(tickDelta);
        float blend = Despertar.fin(t);
        float pitch = Despertar.pitch(t) * (1f - blend) + realPitch * blend;
        // respiración
        pitch += (float) Math.sin(t * 0.09f) * 1.2f * (1f - blend);
        float yaw = focused.getYaw(tickDelta) + Despertar.yaw(t) + (float) Math.sin(t * 0.04f) * 2f * (1f - blend);
        this.setRotation(yaw, pitch);

        // Acostado -> se incorpora ligeramente -> se levanta
        float levantar = Despertar.levantar(t);
        double dy = -1.35 * (1.0 - levantar) + Math.sin(t * 0.09f) * 0.012;
        Vec3d p = this.getPos();
        this.setPos(p.x, p.y + dy, p.z);
    }
}
