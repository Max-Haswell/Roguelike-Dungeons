package greymerk.roguelike.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

public class BlockColumns extends BlockBase {

    private List<IBlockFactory> blocks;

    public BlockColumns() {
        blocks = new ArrayList<IBlockFactory>();
    }

    public BlockColumns(JsonElement data) {
        this();
        for (JsonElement entry : (JsonArray) data) {
            this.addBlock(BlockProvider.create(entry.getAsJsonObject()));
        }
    }

    public void addBlock(IBlockFactory toAdd) {
        blocks.add(toAdd);
    }

    @Override
    public boolean set(IWorldEditor editor, Random rand, Coord pos, boolean fillAir, boolean replaceSolid) {
        int size = blocks.size();
        if (size == 0) return false;
        // Math.abs(Integer.MIN_VALUE) is still negative, and an empty list divided by zero. floorMod is always in range.
        int choice = Math.floorMod(pos.getX() + pos.getZ(), size);
        IBlockFactory block = blocks.get(choice);
        return block.set(editor, rand, pos, fillAir, replaceSolid);
    }

}
