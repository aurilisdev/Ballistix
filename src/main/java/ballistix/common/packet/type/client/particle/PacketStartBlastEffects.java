package ballistix.common.packet.type.client.particle;

import java.util.function.Supplier;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.packet.type.client.ClientBarrierMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.NetworkEvent.Context;

public record PacketStartBlastEffects(BlockPos position, SubtypeBlast blast, double radius) {
    public static void send(ServerLevel level, BlockPos position, SubtypeBlast blast, double radius) {
	if (Double.isFinite(radius) && radius > 0)
	    BlastEffectBroadcaster.sendToViewers(level, position, new PacketStartBlastEffects(position, blast, radius));
    }
    public static void encode(PacketStartBlastEffects p, FriendlyByteBuf buf) {
	buf.writeBlockPos(p.position);
	buf.writeEnum(p.blast);
	buf.writeDouble(p.radius);
    }
    public static PacketStartBlastEffects decode(FriendlyByteBuf buf) {
	return new PacketStartBlastEffects(buf.readBlockPos(), buf.readEnum(SubtypeBlast.class), buf.readDouble());
    }
    public static void handle(PacketStartBlastEffects p, Supplier<Context> context) {
	Context ctx = context.get();
	ctx.enqueueWork(() -> ClientBarrierMethods.handleStartBlastEffects(p.position, p.blast, p.radius));
	ctx.setPacketHandled(true);
    }
}