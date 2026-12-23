package ballistix.common.blast.tier3;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.OptionalLong;
import java.util.concurrent.CompletableFuture;

import org.apache.commons.io.FileUtils;
import org.jspecify.annotations.Nullable;

import com.google.common.util.concurrent.Futures;

import ballistix.api.blast.IBlast;
import ballistix.common.blast.util.Blast;
import ballistix.common.block.subtype.SubtypeBlast;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;
import voltaic.Voltaic;

public class BlastRejuvination extends Blast {
    public BlastRejuvination(Level world, BlockPos position, @Nullable Entity owner, @Nullable Entity blastEntity) {
	super(world, position, owner, blastEntity);
    }

    @Override
    public void doPreExplode() {
	if (!world.isClientSide()) {
	    world.playSound(null, position, SoundEvents.WITHER_SPAWN, SoundSource.BLOCKS, 25, 1);
	}
    }

    @Override
    public IBlast getBlastType() {
	return SubtypeBlast.rejuvination;
    }

    @Override
    public boolean doExplode(int callCount) {
	super.doExplode(callCount);

	if (!(world instanceof ServerLevel currentWorld)) {
	    return true;
	}
	var server = currentWorld.getServer();
	if (server == null) {
	    return true;
	}

	// Based upon implementation from World Edit
	// https://github.com/EngineHub/WorldEdit/blob/version/7.3.x/worldedit-neoforge/src/main/java/com/sk89q/worldedit/neoforge/NeoForgeWorld.java#L228

	try {

	    Path tempDir = Paths.get("BallistixRejuvinationBlast");
	    LevelStorageSource levelStorage = LevelStorageSource.createDefault(tempDir);

	    try {

		LevelStorageSource.LevelStorageAccess session = levelStorage.createAccess("BallistixRejuvinationBlast");

		try {

		    ServerLevel newWorld = new ServerLevel(
			    //
			    server,
			    //
			    Util.backgroundExecutor(),
			    //
			    session,
			    //
			    (ServerLevelData) currentWorld.getLevelData(),
			    //
			    currentWorld.dimension(),
			    //
			    // MC 26.4: the standalone world-gen seed parameter is gone; Neo moved the seed
			    // into the LevelStem as an optional override. MinecraftServer#createLevels
			    // reads
			    // the same value from the server's WorldGenSettings.
			    new LevelStem(currentWorld.dimensionTypeRegistration(),
				    currentWorld.getChunkSource().getGenerator(),
				    OptionalLong.of(server.getWorldGenSettings().options().seed())),
			    //
			    // MC 26.4: the debug/seed/random-sequence tail collapsed into a custom-spawner
			    // list plus the tickTime flag. A reconstruction world spawns nothing extra and
			    // its clock is never driven, so both stay inert.
			    List.of(), false);

		    ChunkPos pos = ChunkPos.containing(position);

		    CompletableFuture<ChunkAccess> loadedChunk = newWorld.getChunkSource()
			    .getChunkFuture(pos.x(), pos.z(), ChunkStatus.FEATURES, true)
			    .thenApply(either -> either.orElse(null));

		    BlockableEventLoop<Runnable> executor = newWorld.getChunkSource().mainThreadProcessor;

		    executor.managedBlock(() -> {
			if (loadedChunk.isDone() && Futures.getUnchecked(loadedChunk) == null) {
			    return false;
			}
			return loadedChunk.isDone();
		    });

		    ChunkAccess newChunk = loadedChunk.getNow(null);
		    ChunkAccess currChunk = currentWorld.getChunk(pos.x(), pos.z());

		    BlockPos start = new BlockPos(pos.getMinBlockX(), newWorld.getMinY(), pos.getMinBlockZ());
		    BlockPos end = new BlockPos(pos.getMaxBlockX(), newWorld.getMaxY(), pos.getMaxBlockZ());

		    BlockPos.betweenClosedStream(start, end).forEach(blockPos -> {

			BlockState newState = newChunk.getBlockState(blockPos);
			BlockState currState = currChunk.getBlockState(blockPos);

			if (newState == currState) {
			    return;
			}

			currentWorld.setBlockAndUpdate(blockPos, newState);

		    });

		    // MC 26.1: MinecraftServer#pollTask became protected, so mirror the
		    // original server-task drain reflectively. Semantics unchanged: run
		    // queued tasks until the queue reports none left, yielding between
		    // rounds like the old busy-poll loop.
		    java.lang.reflect.Method pollTask = net.minecraft.server.MinecraftServer.class
			    .getDeclaredMethod("pollTask");
		    pollTask.setAccessible(true);
		    while ((Boolean) pollTask.invoke(server)) {
			Thread.yield();
		    }

		} catch (Exception e) {
		    e.printStackTrace();
		    Voltaic.LOGGER.info("Rejuvenation Blast at " + position + " has failed.");
		}

	    } catch (Exception e) {
		e.printStackTrace();
		Voltaic.LOGGER.info("Rejuvenation Blast at " + position + " has failed.");
	    } finally {
		FileUtils.deleteDirectory(new File(tempDir.toUri()));
		if (Files.exists(tempDir)) {
		    Voltaic.LOGGER.info(tempDir + " still exists!");
		}
	    }
	} catch (Exception e) {
	    e.printStackTrace();
	    Voltaic.LOGGER.info("Rejuvenation Blast at " + position + " has failed.");
	}

	return true;
    }

}
