package com.despertar.mixin;

import com.despertar.Despertar;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public class KeyboardInputMixin extends Input {
    /** El jugador no se puede mover mientras "despierta". */
    @Inject(method = "tick", at = @At("TAIL"))
    private void despertar$congelar(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
        if (!Despertar.active) return;
        this.pressingForward = false;
        this.pressingBack = false;
        this.pressingLeft = false;
        this.pressingRight = false;
        this.movementForward = 0f;
        this.movementSideways = 0f;
        this.jumping = false;
        this.sneaking = false;
    }
}
