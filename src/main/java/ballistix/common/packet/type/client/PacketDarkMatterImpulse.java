package ballistix.common.packet.type.client;

import ballistix.common.packet.NetworkHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A vanilla explosion packet always spawns particles, even for a movement-only
 * pull.
 */
public record PacketDarkMatterImpulse(Vec3 impulse) implements CustomPacketPayload {

    public static final Type<PacketDarkMatterImpulse> TYPE = new Type<>(NetworkHandler.id("dark_matter_impulse"));
    public static final StreamCodec<ByteBuf, PacketDarkMatterImpulse> CODEC = Vec3.STREAM_CODEC
	    .map(PacketDarkMatterImpulse::new, PacketDarkMatterImpulse::impulse);

    public static void send(ServerPlayer player, Vec3 impulse) {
	if (player.connection.hasChannel(TYPE)) {
	    PacketDistributor.sendToPlayer(player, new PacketDarkMatterImpulse(impulse));
	} else {
	    // Older clients can still receive the resulting server velocity without dust.
	    player.connection.send(new ClientboundSetEntityMotionPacket(player));
	}
    }

    public static void handle(PacketDarkMatterImpulse packet, IPayloadContext context) {
	context.player().pushFromExplosion(packet.impulse);
    }

    @Override
    public Type<PacketDarkMatterImpulse> type() {
	return TYPE;
    }
}