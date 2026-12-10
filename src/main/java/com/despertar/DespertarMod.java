package com.despertar;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;

/** Lado cliente: recibe la orden del servidor y reproduce la secuencia. */
public class DespertarMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(IniciarPayload.ID, (payload, ctx) -> Despertar.start(ctx.client()));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> Despertar.stop(client, false)));
        ClientTickEvents.END_CLIENT_TICK.register(Despertar::tick);

        // Mientras dura el sueño no se puede romper, poner ni usar nada
        AttackBlockCallback.EVENT.register((p, w, hand, pos, dir) -> Despertar.active ? ActionResult.FAIL : ActionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, hand, hit) -> Despertar.active ? ActionResult.FAIL : ActionResult.PASS);
        AttackEntityCallback.EVENT.register((p, w, hand, e, hit) -> Despertar.active ? ActionResult.FAIL : ActionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, hand, e, hit) -> Despertar.active ? ActionResult.FAIL : ActionResult.PASS);
        UseItemCallback.EVENT.register((p, w, hand) ->
                Despertar.active ? TypedActionResult.fail(p.getStackInHand(hand)) : TypedActionResult.pass(p.getStackInHand(hand)));
    }
}
