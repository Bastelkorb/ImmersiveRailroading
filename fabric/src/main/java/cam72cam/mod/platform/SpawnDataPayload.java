package cam72cam.mod.platform;

import cam72cam.mod.ModCore;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Carries {@link SpawnDataEntity#writeSpawnData()} to the client */
public record SpawnDataPayload(int entityId, CompoundTag data) implements CustomPacketPayload {
    public static final Type<SpawnDataPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModCore.MODID, "spawn_data"));

    private static final StreamCodec<RegistryFriendlyByteBuf, SpawnDataPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SpawnDataPayload::entityId,
            ByteBufCodecs.TRUSTED_COMPOUND_TAG, SpawnDataPayload::data,
            SpawnDataPayload::new
    );

    static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
    }

    @Override
    public Type<SpawnDataPayload> type() {
        return TYPE;
    }
}
