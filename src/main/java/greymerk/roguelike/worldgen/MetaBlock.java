package greymerk.roguelike.worldgen;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import greymerk.roguelike.util.Log;

public class MetaBlock extends BlockBase {

    private Block block;
    private int meta;
    private int flag;

    public MetaBlock(Block block) {
        this(block, 0, 2);
    }

    public MetaBlock(Block block, int meta) {
        this(block, meta, 2);
    }

    public MetaBlock(Block block, int meta, int flag) {
        this.block = block;
        this.meta = meta;
        this.flag = flag;
    }

    public MetaBlock(JsonElement data) {
        JsonObject json = (JsonObject) data;

        // A block entry without "name" used to NPE here, which aborted the whole settings file.
        if (!json.has("name")) {
            Log.LOGGER.error("Block definition without a \"name\" in settings, using minecraft:stone instead");
            this.block = Blocks.stone;
            meta = 0;
            flag = 2;
            return;
        }

        String name = json.get("name").getAsString();
        Object registered = Block.blockRegistry.getObject(name);
        if (registered instanceof Block) {
            this.block = (Block) registered;
        } else {
            Log.LOGGER.error("Unknown block \"{}\" in settings, using minecraft:stone instead", name);
            this.block = Blocks.stone;
        }

        // Metadata is four bits per block in the chunk, and setBlock flags are three bits. Both used to be stored raw.
        int meta = json.has("meta") ? json.get("meta").getAsInt() : 0;
        if (meta < 0 || meta > 15) {
            Log.LOGGER.warn("Block \"{}\" has meta {} outside 0..15, clamping it", name, meta);
            meta = Math.max(0, Math.min(15, meta));
        }
        this.meta = meta;

        int flag = json.has("flag") ? json.get("flag").getAsInt() : 2;
        this.flag = flag < 0 ? 0 : Math.min(7, flag);
    }

    public MetaBlock(MetaBlock toCopy) {
        this.block = toCopy.block;
        this.meta = toCopy.meta;
        this.flag = toCopy.flag;
    }

    public Block getBlock() {
        return block;
    }

    public int getMeta() {
        return meta;
    }

    public int getFlag() {
        return flag;
    }

    public void setBlockID(Block in) {
        block = in;
    }

    public void setMeta(int in) {
        meta = in;
    }

    public void setFlag(int in) {
        flag = in;
    }

    public boolean set(IWorldEditor editor, Coord pos) {
        return editor.setBlock(pos, this, true, true);
    }

    public Material getMaterial() {
        return this.block.getMaterial();
    }

    public boolean isOpaqueCube() {
        return this.block.isOpaqueCube();
    }

    @Override
    public boolean set(IWorldEditor editor, Random rand, Coord pos, boolean fillAir, boolean replaceSolid) {
        return editor.setBlock(pos, this, fillAir, replaceSolid);
    }

}
