package ballistix.common.packet;

import ballistix.Ballistix;
import ballistix.common.packet.type.client.PacketDarkMatterImpulse;
import ballistix.common.packet.type.client.PacketPushPlayer;
import ballistix.common.packet.type.client.PacketSetSearchRadarTrackedClient;
import ballistix.common.packet.type.client.particle.PacketCraterGround;
import ballistix.common.packet.type.client.particle.PacketSpawnBlastParticle;
import ballistix.common.packet.type.client.particle.PacketStartBlastEffects;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = Ballistix.ID)
public class NetworkHandler {
    private static final String PROTOCOL_VERSION = "1";

    @SubscribeEvent
    public static void registerPackets(final RegisterPayloadHandlersEvent event) {

	final PayloadRegistrar registry = event.registrar(Ballistix.ID).versioned(PROTOCOL_VERSION).optional();

	// CLIENTBOUND

	registry.playToClient(PacketSetSearchRadarTrackedClient.TYPE, PacketSetSearchRadarTrackedClient.CODEC,
		PacketSetSearchRadarTrackedClient::handle);
	registry.playToClient(PacketSpawnBlastParticle.TYPE, PacketSpawnBlastParticle.CODEC,
		PacketSpawnBlastParticle::handle);
	registry.playToClient(PacketPushPlayer.TYPE, PacketPushPlayer.CODEC, PacketPushPlayer::handle);
	registry.playToClient(PacketDarkMatterImpulse.TYPE, PacketDarkMatterImpulse.CODEC,
		PacketDarkMatterImpulse::handle);
	registry.playToClient(PacketStartBlastEffects.TYPE, PacketStartBlastEffects.CODEC,
		PacketStartBlastEffects::handle);
	registry.playToClient(PacketCraterGround.TYPE, PacketCraterGround.CODEC, PacketCraterGround::handle);

    }

    public static Identifier id(String name) {
	return Ballistix.rl(name);
    }
}
