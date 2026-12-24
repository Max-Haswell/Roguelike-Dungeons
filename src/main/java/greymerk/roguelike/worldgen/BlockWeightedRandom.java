package greymerk.roguelike.worldgen;

import java.util.Random;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import greymerk.roguelike.util.WeightedChoice;
import greymerk.roguelike.util.WeightedRandomizer;

public class BlockWeightedRandom extends BlockBase {

    private WeightedRandomizer<IBlockFactory> blocks;

    public BlockWeightedRandom() {
        blocks = new WeightedRandomizer<IBlockFactory>();
    }

    public BlockWeightedRandom(JsonElement data) {
        this();
        for (JsonElement entry : (JsonArray) data) {
            JsonObject d = entry.getAsJsonObject();
            int weight = d.has("weight") ? d.get("weight").getAsInt() : 1;
            IBlockFactory toAdd = BlockProvider.create(d);
            this.addBlock(toAdd, weight);
        }
    }

    public void addBlock(IBlockFactory toAdd, int weight) {
        blocks.add(new WeightedChoice<IBlockFactory>(toAdd, weight));
    }

    @Override
    public boolean set(IWorldEditor editor, Random rand, Coord pos, boolean fillAir, boolean replaceSolid) {
        // get() returns null when every weight is zero or negative, which used to NPE here.
        IBlockFactory block = blocks.get(rand);
        if (block == null) return false;
        return block.set(editor, rand, pos, fillAir, replaceSolid);
    }
}
