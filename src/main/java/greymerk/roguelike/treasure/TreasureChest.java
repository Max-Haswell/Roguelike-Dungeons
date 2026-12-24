package greymerk.roguelike.treasure;

import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;

import greymerk.roguelike.util.Log;
import greymerk.roguelike.worldgen.Coord;
import greymerk.roguelike.worldgen.IWorldEditor;
import greymerk.roguelike.worldgen.MetaBlock;

public class TreasureChest implements ITreasureChest {

    protected Inventory inventory;
    protected Treasure type;
    protected Random rand;
    private int level;

    public TreasureChest(Treasure type) {
        this.type = type;
        this.level = 0;
    }

    public ITreasureChest generate(IWorldEditor editor, Random rand, Coord pos, int level, boolean trapped) {

        this.rand = rand;
        this.level = level;

        MetaBlock chestType = new MetaBlock(trapped ? Blocks.trapped_chest : Blocks.chest);

        if (!chestType.set(editor, pos)) {
            return null;
        }

        // The block can be placed while the tile entity is missing (chunk not fully loaded, another mod replacing
        // the block). Such a chest has no inventory, so it must not be registered as a loot target.
        TileEntity tileEntity = editor.getTileEntity(pos);
        if (!(tileEntity instanceof TileEntityChest)) {
            Log.LOGGER.warn("Chest at {} has no tile entity, loot will not be placed there", pos);
            return null;
        }

        this.inventory = new Inventory(rand, (TileEntityChest) tileEntity);

        editor.addChest(this);
        return this;
    }

    @Override
    public boolean setSlot(int slot, ItemStack item) {
        return this.inventory.setInventorySlot(slot, item);
    }

    @Override
    public boolean setRandomEmptySlot(ItemStack item) {
        return this.inventory.setRandomEmptySlot(item);
    }

    @Override
    public boolean isEmptySlot(int slot) {
        return this.inventory.isEmptySlot(slot);
    }

    @Override
    public Treasure getType() {
        return this.type;
    }

    @Override
    public int getSize() {
        return this.inventory.getInventorySize();
    }

    @Override
    public int getLevel() {
        if (level < 0) return 0;
        if (level > 4) return 4;
        return this.level;
    }

}
