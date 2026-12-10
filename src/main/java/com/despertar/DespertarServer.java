package com.despertar;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Lado servidor: detecta la primera vez que un jugador entra al mundo/servidor y le manda la orden
 * de reproducir la secuencia. Los jugadores ya vistos se guardan en <mundo>/despertar_vistos.txt
 */
public class DespertarServer implements ModInitializer {
    /** Ticks de espera tras entrar (para que cargue el terreno). */
    private static final int ESPERA = 60;
    /** Duración de la secuencia en ticks (debe coincidir con Despertar.TOTAL en el cliente). */
    private static final int DURACION = 780;

    private static final Set<UUID> vistos = new HashSet<>();
    private static final Map<UUID, Integer> pendientes = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(IniciarPayload.ID, IniciarPayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTED.register(this::cargar);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { vistos.clear(); pendientes.clear(); });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            UUID id = handler.player.getUuid();
            if (!vistos.contains(id)) pendientes.put(id, ESPERA);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> pendientes.remove(handler.player.getUuid()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Iterator<Map.Entry<UUID, Integer>> it = pendientes.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Integer> e = it.next();
                int left = e.getValue() - 1;
                if (left > 0) { e.setValue(left); continue; }
                it.remove();
                ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
                // Solo se marca como visto si el cliente tiene el mod (así no se pierde la intro)
                if (p != null && enviar(p)) {
                    vistos.add(e.getKey());
                    guardar(server);
                }
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) ->
                dispatcher.register(CommandManager.literal("despertar")
                        .requires(s -> s.hasPermissionLevel(2))
                        .executes(c -> {
                            enviar(c.getSource().getPlayerOrThrow());
                            return 1;
                        })
                        .then(CommandManager.literal("reproducir")
                                .then(CommandManager.argument("jugadores", EntityArgumentType.players())
                                        .executes(c -> {
                                            int n = 0;
                                            for (ServerPlayerEntity p : EntityArgumentType.getPlayers(c, "jugadores")) {
                                                if (enviar(p)) n++;
                                            }
                                            final int total = n;
                                            c.getSource().sendFeedback(() -> Text.literal("Despertar enviado a " + total + " jugador(es)."), true);
                                            return n;
                                        })))
                        .then(CommandManager.literal("reset")
                                .executes(c -> {
                                    vistos.clear();
                                    guardar(c.getSource().getServer());
                                    c.getSource().sendFeedback(() -> Text.literal("Despertar: la intro volverá a salir a todos al entrar."), true);
                                    return 1;
                                }))));
    }

    /** Devuelve false si el cliente no tiene el mod. */
    private static boolean enviar(ServerPlayerEntity p) {
        if (!ServerPlayNetworking.canSend(p, IniciarPayload.ID)) return false;
        ServerPlayNetworking.send(p, new IniciarPayload());
        // Protegido mientras dura la secuencia
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, DURACION + 40, 4, false, false, false));
        return true;
    }

    private static Path archivo(MinecraftServer s) {
        return s.getSavePath(WorldSavePath.ROOT).resolve("despertar_vistos.txt");
    }

    private void cargar(MinecraftServer server) {
        vistos.clear();
        try {
            Path f = archivo(server);
            if (Files.exists(f)) {
                for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                    try { if (!l.isBlank()) vistos.add(UUID.fromString(l.trim())); } catch (IllegalArgumentException ignored) { }
                }
            }
        } catch (IOException e) {
            System.err.println("[Despertar] Error leyendo vistos: " + e);
        }
    }

    private static void guardar(MinecraftServer server) {
        try {
            List<String> l = new ArrayList<>();
            for (UUID u : vistos) l.add(u.toString());
            Files.write(archivo(server), l, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[Despertar] Error guardando vistos: " + e);
        }
    }
}
