package ballistix.common.packet.type.client.particle;

import ballistix.common.packet.NetworkHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

final class BlastEffectBroadcaster {
    private BlastEffectBroadcaster() {}

    static void sendToViewers(ServerLevel level, BlockPos position, Object packet) {
	Vec3 centre = Vec3.atCenterOf(position);
	for (ServerPlayer player : level.players()) {
	    if (player.distanceToSqr(centre) <= 512 * 512 && NetworkHandler.EFFECTS.isRemotePresent(player.connection.connection))
		NetworkHandler.EFFECTS.send(PacketDistributor.PLAYER.with(() -> player), packet);
	}
    }
}