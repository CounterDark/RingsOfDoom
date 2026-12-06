package dev.counterdark.ringsofdoom.network;

import dev.counterdark.ringsofdoom.RingsOfDoom;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client: the player entered a new region or ring (DESIGN §3.3). Data only; the client decides how and
 * for how long to show it. The name is a Component, so the client translates it into its own language.
 *
 * @param ring         ring at the player's position
 * @param averageLevel average level of monsters spawning there, for the player's World Tier
 * @param regionName   e.g. "Ashen Forest"
 */
public record RegionTitlePayload(int ring, int averageLevel, Component regionName) implements CustomPacketPayload {
    public static final Type<RegionTitlePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(RingsOfDoom.MODID, "region_title"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RegionTitlePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RegionTitlePayload::ring,
            ByteBufCodecs.VAR_INT, RegionTitlePayload::averageLevel,
            ComponentSerialization.STREAM_CODEC, RegionTitlePayload::regionName,
            RegionTitlePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
