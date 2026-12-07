package ballistix.common.packet.type.client.particle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.packet.type.client.ClientBarrierMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.NetworkEvent.Context;

public record PacketCraterGround(BlockPos origin, SubtypeBlast blast, List<BlockPos> floors) {
    private static final int MAX_FLOORS = 2500;

    public PacketCraterGround {
	if (floors.size() > MAX_FLOORS) throw new IllegalArgumentException("Too many crater samples");
	floors = List.copyOf(floors);
    }
    public static void send(ServerLevel level, BlockPos origin, SubtypeBlast blast, List<BlockPos> floors) {
	BlastEffectBroadcaster.sendToViewers(level, origin, new PacketCraterGround(origin, blast, floors));
    }
    public static void encode(PacketCraterGround p, FriendlyByteBuf buf) {
	buf.writeBlockPos(p.origin);
	buf.writeEnum(p.blast);
	buf.writeCollection(p.floors, FriendlyByteBuf::writeBlockPos);
    }
    public static PacketCraterGround decode(FriendlyByteBuf buf) {
	BlockPos origin = buf.readBlockPos();
	SubtypeBlast blast = buf.readEnum(SubtypeBlast.class);
	int count = buf.readVarInt();
	if (count < 0 || count > MAX_FLOORS) throw new IllegalArgumentException("Invalid crater sample count: " + count);
	List<BlockPos> floors = new ArrayList<>(count);
	for (int i = 0; i < count; i++) floors.add(buf.readBlockPos());
	return new PacketCraterGround(origin, blast, floors);
    }
    public static void handle(PacketCraterGround p, Supplier<Context> context) {
	Context ctx = context.get();
	ctx.enqueueWork(() -> ClientBarrierMethods.handleCraterGround(p.origin, p.blast, p.floors));
	ctx.setPacketHandled(true);
    }
}