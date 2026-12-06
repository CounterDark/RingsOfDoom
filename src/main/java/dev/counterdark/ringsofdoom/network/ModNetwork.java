package dev.counterdark.ringsofdoom.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Payload registration. See https://docs.neoforged.net/docs/networking/payload
 *
 * <p>Client-bound payloads are registered here without a handler: the handler lives in client code
 * ({@code RingsOfDoomClient}, via RegisterClientPayloadHandlersEvent), so a dedicated server never loads it.
 */
public final class ModNetwork {
    private ModNetwork() {}

    /** Bump when a payload's format changes; client and server must agree. */
    private static final String PROTOCOL_VERSION = "1";

    /** Mod-bus listener. */
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToClient(RegionTitlePayload.TYPE, RegionTitlePayload.STREAM_CODEC);
    }
}
