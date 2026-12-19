package me.cortex.voxy.client;

import me.cortex.voxy.common.Logger;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/*
 * Optional world id sent by the server-side "voxyworldid" mod during the configuration phase.
 * Since MC 26.4 the server no longer sends the hashed seed, so every world behind the same server address would
 * share the same LoD storage. When the server mod is installed it sends SHA-256(world seed + level name) (as hex),
 * and that id is used in place of seed 0 in the WorldIdentifier, giving each world its own storage folders.
 * Without the server mod nothing is received and behaviour is exactly as before (seed 0).
 * Singleplayer/LAN host and Realms never use it (see VoxyClient's CLIENT_SEED_RESOLVER).
 */
public final class ServerWorldId {
    private ServerWorldId() {}

    public record WorldIdPayload(String id) implements CustomPacketPayload {
        //Must match the server mod exactly
        public static final Type<WorldIdPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("voxyworldid", "world_id"));
        public static final StreamCodec<FriendlyByteBuf, WorldIdPayload> CODEC = ByteBufCodecs.stringUtf8(64).map(WorldIdPayload::new, WorldIdPayload::id).cast();

        @Override
        public Type<WorldIdPayload> type() {
            return TYPE;
        }
    }

    private static volatile String worldId;

    public static void init() {
        PayloadTypeRegistry.clientboundConfiguration().register(WorldIdPayload.TYPE, WorldIdPayload.CODEC);

        //Forget the id of the previous connection/configuration, so a server without the mod behaves as before
        ClientConfigurationConnectionEvents.INIT.register((handler, client) -> worldId = null);
        ClientConfigurationConnectionEvents.DISCONNECT.register((handler, client) -> worldId = null);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> worldId = null);

        ClientConfigurationNetworking.registerGlobalReceiver(WorldIdPayload.TYPE, (payload, context) -> {
            String id = payload.id();
            if (id == null || !id.matches("[0-9a-f]{64}")) {
                Logger.warn("Ignoring invalid world id from server: " + id);
                return;
            }
            worldId = id;
            Logger.info("Received world id " + id.substring(0, 16) + "... from server, using it for LoD storage");
        });
    }

    /**
     * The biome seed to use for levels of a remote (non-singleplayer) server:
     * derived from the received world id, or 0 (as before) when none was received or on Realms.
     */
    public static long remoteBiomeSeed() {
        String id = worldId;
        if (id == null) {
            return 0L;
        }
        var serverData = Minecraft.getInstance().getCurrentServer();
        if (serverData != null && serverData.isRealm()) {
            return 0L;
        }
        return Long.parseUnsignedLong(id.substring(0, 16), 16);
    }
}
