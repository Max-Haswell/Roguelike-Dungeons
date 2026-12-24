package greymerk.roguelike.dungeon.base;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import greymerk.roguelike.config.RogueConfig;
import greymerk.roguelike.util.Log;
import greymerk.roguelike.util.WeightedChoice;
import greymerk.roguelike.util.WeightedRandomizer;

public class DungeonFactory implements IDungeonFactory {

    private List<DungeonRoom> singles;
    private WeightedRandomizer<DungeonRoom> multiple;
    private DungeonRoom base;

    // Index into "singles" instead of removing entries: the factory used to be consumed by generating a level, so
    // generating the same settings twice (or reusing cached settings) silently lost all "single" rooms.
    private int nextSingle;

    public DungeonFactory(DungeonRoom base) {
        singles = new ArrayList<DungeonRoom>();
        multiple = new WeightedRandomizer<DungeonRoom>();
        this.base = base;
    }

    public DungeonFactory() {
        this(DungeonRoom.CORNER);
    }

    public DungeonFactory(JsonArray json) {
        this();

        for (JsonElement e : json) {
            JsonObject entry = e.getAsJsonObject();

            if (!entry.has("mode") || !entry.has("type")) {
                Log.LOGGER.error("Room entry needs \"mode\" and \"type\" in settings, skipping it");
                continue;
            }

            String mode = entry.get("mode").getAsString();
            DungeonRoom room;
            try {
                room = DungeonRoom.valueOf(entry.get("type").getAsString());
            } catch (IllegalArgumentException ex) {
                Log.LOGGER.error("Unknown room type \"{}\" in settings, skipping it", entry.get("type").getAsString());
                continue;
            }

            if (mode.equals("single")) {
                this.addSingle(room);
            }

            if (mode.equals("random")) {
                int weight = entry.has("weight") ? entry.get("weight").getAsInt() : 1;
                this.addRandom(room, weight);
            }
        }
    }

    public DungeonFactory(DungeonFactory toCopy) {
        singles = new ArrayList<DungeonRoom>();
        singles.addAll(toCopy.singles);
        this.base = toCopy.base;

        multiple = new WeightedRandomizer<DungeonRoom>(toCopy.multiple);
    }

    public void addSingle(DungeonRoom type) {
        singles.add(type);
    }

    public void addByRatio(DungeonRoom toAdd, int rate) {
        if (rate <= 0) return;

        int max = RogueConfig.getInt(RogueConfig.LEVELMAXROOMS);
        int numRooms = max / rate;

        if (numRooms == 0) {
            addSingle(toAdd);
            return;
        }

        for (int i = 0; i < numRooms; ++i) {
            addSingle(toAdd);
        }
    }

    public void addRandom(DungeonRoom type, int weight) {
        multiple.add(new WeightedChoice<DungeonRoom>(type, weight));
    }

    @Override
    public IDungeonRoom get(Random rand) {
        if (nextSingle < singles.size()) return DungeonRoom.getInstance(singles.get(nextSingle++));

        DungeonRoom random = multiple.get(rand);
        if (random != null) return DungeonRoom.getInstance(random);

        return DungeonRoom.getInstance(base == null ? DungeonRoom.CORNER : base);
    }
}
