package greymerk.roguelike.dungeon.segment;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import greymerk.roguelike.util.EnumLookup;
import greymerk.roguelike.util.Log;
import greymerk.roguelike.util.WeightedChoice;
import greymerk.roguelike.util.WeightedRandomizer;

public class SegmentGeneratorCustom extends SegmentGeneratorBase {

    public SegmentGeneratorCustom(JsonObject json) {

        if (json.has("segments")) {
            segments = new WeightedRandomizer<Segment>();
            JsonArray data = json.get("segments").getAsJsonArray();
            for (JsonElement e : data) {
                if (!e.isJsonObject()) continue;
                JsonObject weighted = e.getAsJsonObject();
                if (!weighted.has("type")) {
                    Log.LOGGER.error("Segment entry without a \"type\" in settings, skipping it");
                    continue;
                }
                Segment type = EnumLookup.getOrNull(Segment.class, weighted.get("type").getAsString(), "segment type");
                if (type == null) continue;
                int weight = weighted.has("weight") ? weighted.get("weight").getAsInt() : 1;
                segments.add(new WeightedChoice<Segment>(type, weight));
            }
        }

        if (json.has("arch")) {
            arch = EnumLookup.get(Segment.class, json.get("arch").getAsString(), Segment.ARCH, "segment arch");
        }

    }
}
