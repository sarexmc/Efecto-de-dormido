package com.despertar.mixin;

import com.despertar.Despertar;
import com.despertar.DespertarOverlay;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    /** Durante la secuencia se oculta todo el HUD y se dibuja solo nuestro overlay. */
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void despertar$render(DrawContext context, RenderTickCounter counter, CallbackInfo ci) {
        if (Despertar.active) {
            DespertarOverlay.render(context, counter.getTickDelta(false));
            ci.cancel();
        }
    }
}
