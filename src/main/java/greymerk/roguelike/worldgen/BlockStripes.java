package greymerk.roguelike.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

public class BlockStripes extends BlockBase {

    private List<IBlockFactory> blocks;

    public BlockStripes() {
        blocks = new ArrayList<IBlockFactory>();
    }

    public BlockStripes(JsonElement data) {
        this();
        for (JsonElement entry : (JsonArray) data) {
            this.addBlock(BlockProvider.create(entry.getAsJsonObject()));
        }
    }

    public void addBlock(IBlockFactory toAdd) {
        blocks.add(toAdd);
    }

    @Override
    public boolean set(IWorldEditor editor, Random rand, Coord origin, boolean fillAir, boolean replaceSolid) {
        int size = blocks.size();
        if (size == 0) return false;
        int choice = Math.floorMod(origin.getX() + origin.getY() + origin.getZ(), size);
        IBlockFactory block = blocks.get(choice);
        return block.set(editor, rand, origin, fillAir, replaceSolid);
    }
}
