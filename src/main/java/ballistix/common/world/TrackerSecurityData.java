package ballistix.common.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import ballistix.Ballistix;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;

public class TrackerSecurityData extends SavedData {

    private static final String DATA_NAME = "ballistix_tracker_security";

    /**
     * One stored tracker revision. {@link UUIDUtil#CODEC} serialises the UUID as an
     * IntArrayTag, exactly like the removed {@code CompoundTag#putUUID}, so worlds
     * saved by 1.21.4 keep loading unchanged. Do not swap it for a string UUID or
     * an int list.
     */
    record Entry(UUID uuid, long revision) {

	static final Codec<Entry> CODEC = RecordCodecBuilder
		.create(instance -> instance.group(UUIDUtil.CODEC.fieldOf("uuid").forGetter(Entry::uuid),
			Codec.LONG.fieldOf("revision").forGetter(Entry::revision)).apply(instance, Entry::new));
    }

    private final HashMap<UUID, Long> revisions = new HashMap<>();

    /*
     * 1.21.5 removed SavedData#load/#save; persistence now runs through a codec
     * bound to a SavedDataType. The "entries" key and the per-entry shape are kept
     * as they were.
     */
    public static final Codec<TrackerSecurityData> CODEC = RecordCodecBuilder.create(instance -> instance
	    .group(Codec.list(Entry.CODEC).fieldOf("entries").forGetter(TrackerSecurityData::writeEntries))
	    .apply(instance, TrackerSecurityData::readEntries));

    // MC 26.1: SavedDataType is keyed by an Identifier and the diamond no longer
    // infers (same shape as Modular-Forcefields' FortronFieldData).
    public static final SavedDataType<TrackerSecurityData> TYPE = new SavedDataType<TrackerSecurityData>(
	    Ballistix.rl(DATA_NAME), TrackerSecurityData::new, CODEC);

    public TrackerSecurityData() {
    }

    private static List<Entry> writeEntries(TrackerSecurityData data) {

	List<Entry> entries = new ArrayList<>();

	for (Map.Entry<UUID, Long> entry : data.revisions.entrySet()) {
	    entries.add(new Entry(entry.getKey(), entry.getValue()));
	}

	return entries;
    }

    private static TrackerSecurityData readEntries(List<Entry> entries) {

	TrackerSecurityData data = new TrackerSecurityData();

	for (Entry entry : entries) {
	    data.revisions.put(entry.uuid(), entry.revision());
	}

	return data;
    }

    public long getRevision(UUID uuid) {
	return revisions.getOrDefault(uuid, 0L);
    }

    public long incrementRevision(UUID uuid) {

	long revision = getRevision(uuid) + 1L;

	revisions.put(uuid, revision);
	setDirty();

	return revision;
    }

    public static TrackerSecurityData get(MinecraftServer server) {

	/*
	 * Always store this in the overworld data storage so tracking revisions are
	 * shared between every dimension.
	 */
	ServerLevel overworld = server.overworld();
	SavedDataStorage storage = overworld.getDataStorage();

	return storage.computeIfAbsent(TYPE);
    }
}