package ballistix.api.missile;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import ballistix.Ballistix;
import ballistix.api.missile.virtual.VirtualMissile;
import ballistix.api.missile.virtual.VirtualProjectile;
import ballistix.registers.BallistixAttachmentTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@EventBusSubscriber(modid = Ballistix.ID)
public class MissileManager {

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {

	ServerLevel overworld = event.getServer().overworld();

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualMissile>> missiles = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_MISSILES);

	for (Map.Entry<ResourceKey<Level>, HashMap<UUID, VirtualMissile>> entry : missiles.entrySet()) {

	    ServerLevel level = event.getServer().getLevel(entry.getKey());

	    // level isn't loaded
	    if (level == null) {
		continue;
	    }

	    Iterator<Map.Entry<UUID, VirtualMissile>> it = entry.getValue().entrySet().iterator();

	    while (it.hasNext()) {

		Map.Entry<UUID, VirtualMissile> active = it.next();

		active.getValue().tick(level);

		if (active.getValue().hasExploded()) {
		    it.remove();
		}

	    }

	}

	overworld.setData(BallistixAttachmentTypes.ACTIVE_MISSILES, missiles);

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualBullet>> bullets = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_BULLETS);

	for (Map.Entry<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualBullet>> entry : bullets.entrySet()) {

	    ServerLevel level = event.getServer().getLevel(entry.getKey());

	    // level isn't loaded
	    if (level == null) {
		continue;
	    }

	    Iterator<Map.Entry<UUID, VirtualProjectile.VirtualBullet>> it = entry.getValue().entrySet().iterator();

	    while (it.hasNext()) {

		Map.Entry<UUID, VirtualProjectile.VirtualBullet> active = it.next();

		active.getValue().tick(level);

		if (active.getValue().hasExploded()) {
		    it.remove();
		}

	    }

	}

	overworld.setData(BallistixAttachmentTypes.ACTIVE_BULLETS, bullets);

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualRailgunRound>> railgunrounds = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_RAILGUNROUNDS);

	for (Map.Entry<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualRailgunRound>> entry : railgunrounds
		.entrySet()) {

	    ServerLevel level = event.getServer().getLevel(entry.getKey());

	    // level isn't loaded
	    if (level == null) {
		continue;
	    }

	    Iterator<Map.Entry<UUID, VirtualProjectile.VirtualRailgunRound>> it = entry.getValue().entrySet()
		    .iterator();

	    while (it.hasNext()) {

		Map.Entry<UUID, VirtualProjectile.VirtualRailgunRound> active = it.next();

		active.getValue().tick(level);

		if (active.getValue().hasExploded()) {
		    it.remove();
		}

	    }

	}

	overworld.setData(BallistixAttachmentTypes.ACTIVE_RAILGUNROUNDS, railgunrounds);

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualSAM>> sams = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_SAMS);

	for (Map.Entry<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualSAM>> entry : sams.entrySet()) {

	    ServerLevel level = event.getServer().getLevel(entry.getKey());

	    // level isn't loaded
	    if (level == null) {
		continue;
	    }

	    Iterator<Map.Entry<UUID, VirtualProjectile.VirtualSAM>> it = entry.getValue().entrySet().iterator();

	    while (it.hasNext()) {

		Map.Entry<UUID, VirtualProjectile.VirtualSAM> active = it.next();

		active.getValue().tick(level);

		if (active.getValue().hasExploded()) {
		    it.remove();
		}

	    }

	}

	overworld.setData(BallistixAttachmentTypes.ACTIVE_SAMS, sams);

    }

    public static void addMissile(@Nullable ResourceKey<Level> key, VirtualMissile missile) {

	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return;

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualMissile>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_MISSILES);

	HashMap<UUID, VirtualMissile> virtual = data.getOrDefault(key, new HashMap<>());

	virtual.put(missile.getId(), missile);

	data.put(key, virtual);

	overworld.setData(BallistixAttachmentTypes.ACTIVE_MISSILES, data);

    }

    public static void removeMissile(@Nullable ResourceKey<Level> level, @Nullable UUID id) {

	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return;

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualMissile>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_MISSILES);

	HashMap<UUID, VirtualMissile> virtual = data.getOrDefault(level, new HashMap<>());

	virtual.remove(id);

	overworld.setData(BallistixAttachmentTypes.ACTIVE_MISSILES, data);

    }

    public static Collection<VirtualMissile> getMissilesForLevel(@Nullable ResourceKey<Level> level) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return java.util.List.of();

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualMissile>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_MISSILES);

	HashMap<UUID, VirtualMissile> virtual = data.getOrDefault(level, new HashMap<>());

	return virtual.values();
    }

    @Nullable
    public static VirtualMissile getMissile(@Nullable ResourceKey<Level> level, @Nullable UUID id) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return null;

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualMissile>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_MISSILES);

	HashMap<UUID, VirtualMissile> virtual = data.getOrDefault(level, new HashMap<>());

	return virtual.get(id);
    }

    public static void wipeAllMissiles() {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return;
	overworld.removeData(BallistixAttachmentTypes.ACTIVE_MISSILES);
    }

    public static void addBullet(@Nullable ResourceKey<Level> key, VirtualProjectile.VirtualBullet bullet) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return;

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualBullet>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_BULLETS);

	HashMap<UUID, VirtualProjectile.VirtualBullet> virtual = data.getOrDefault(key, new HashMap<>());

	virtual.put(bullet.id, bullet);

	data.put(key, virtual);

	overworld.setData(BallistixAttachmentTypes.ACTIVE_BULLETS, data);
    }

    public static VirtualProjectile.@Nullable VirtualBullet getBullet(@Nullable ResourceKey<Level> level,
	    @Nullable UUID id) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return null;

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualBullet>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_BULLETS);

	HashMap<UUID, VirtualProjectile.VirtualBullet> virtual = data.getOrDefault(level, new HashMap<>());

	return virtual.get(id);
    }

    public static Collection<VirtualProjectile.VirtualBullet> getBulletsForLevel(@Nullable ResourceKey<Level> level) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return java.util.List.of();

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualBullet>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_BULLETS);

	HashMap<UUID, VirtualProjectile.VirtualBullet> virtual = data.getOrDefault(level, new HashMap<>());

	return virtual.values();
    }

    public static void wipeAllBullets() {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return;
	overworld.removeData(BallistixAttachmentTypes.ACTIVE_BULLETS);
    }

    public static void addRailgunRound(@Nullable ResourceKey<Level> key,
	    VirtualProjectile.VirtualRailgunRound railgun) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return;

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualRailgunRound>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_RAILGUNROUNDS);

	HashMap<UUID, VirtualProjectile.VirtualRailgunRound> virtual = data.getOrDefault(key, new HashMap<>());

	virtual.put(railgun.id, railgun);

	data.put(key, virtual);

	overworld.setData(BallistixAttachmentTypes.ACTIVE_RAILGUNROUNDS, data);
    }

    public static VirtualProjectile.@Nullable VirtualRailgunRound getRailgunRound(@Nullable ResourceKey<Level> level,
	    @Nullable UUID id) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return null;

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualRailgunRound>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_RAILGUNROUNDS);

	HashMap<UUID, VirtualProjectile.VirtualRailgunRound> virtual = data.getOrDefault(level, new HashMap<>());

	return virtual.get(id);
    }

    public static Collection<VirtualProjectile.VirtualRailgunRound> getRailgunRoundsForLevel(
	    @Nullable ResourceKey<Level> level) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return java.util.List.of();

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualRailgunRound>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_RAILGUNROUNDS);

	HashMap<UUID, VirtualProjectile.VirtualRailgunRound> virtual = data.getOrDefault(level, new HashMap<>());

	return virtual.values();
    }

    public static void wipeAllRailgunRounds() {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return;
	overworld.removeData(BallistixAttachmentTypes.ACTIVE_RAILGUNROUNDS);
    }

    public static void addSAM(ResourceKey<Level> key, VirtualProjectile.VirtualSAM bullet) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return;

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualSAM>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_SAMS);

	HashMap<UUID, VirtualProjectile.VirtualSAM> virtual = data.getOrDefault(key, new HashMap<>());

	virtual.put(bullet.id, bullet);

	data.put(key, virtual);

	overworld.setData(BallistixAttachmentTypes.ACTIVE_SAMS, data);
    }

    public static VirtualProjectile.@Nullable VirtualSAM getSAM(@Nullable ResourceKey<Level> level, @Nullable UUID id) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return null;

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualSAM>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_SAMS);

	HashMap<UUID, VirtualProjectile.VirtualSAM> virtual = data.getOrDefault(level, new HashMap<>());

	return virtual.get(id);
    }

    public static Collection<VirtualProjectile.VirtualSAM> getSAMsForLevel(@Nullable ResourceKey<Level> level) {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return java.util.List.of();

	HashMap<ResourceKey<Level>, HashMap<UUID, VirtualProjectile.VirtualSAM>> data = overworld
		.getData(BallistixAttachmentTypes.ACTIVE_SAMS);

	HashMap<UUID, VirtualProjectile.VirtualSAM> virtual = data.getOrDefault(level, new HashMap<>());

	return virtual.values();
    }

    public static void wipeAllSAMs() {
	ServerLevel overworld = getOverworld();
	if (overworld == null)
	    return;
	overworld.removeData(BallistixAttachmentTypes.ACTIVE_SAMS);
    }

    private static @Nullable ServerLevel getOverworld() {
	var server = ServerLifecycleHooks.getCurrentServer();
	return server == null ? null : server.overworld();
    }

}
