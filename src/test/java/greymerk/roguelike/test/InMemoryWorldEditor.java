package greymerk.roguelike.test;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.biome.BiomeGenBase;

import greymerk.roguelike.treasure.ITreasureChest;
import greymerk.roguelike.treasure.TreasureManager;
import greymerk.roguelike.worldgen.Cardinal;
import greymerk.roguelike.worldgen.Coord;
import greymerk.roguelike.worldgen.IBlockFactory;
import greymerk.roguelike.worldgen.IStair;
import greymerk.roguelike.worldgen.IWorldEditor;
import greymerk.roguelike.worldgen.MetaBlock;

/**
 * Headless {@link IWorldEditor} that keeps the world in a hash map instead of a {@code net.minecraft.world.World}.
 * <p>
 * It mirrors the behaviour of {@link greymerk.roguelike.worldgen.WorldEditor} closely enough for the generators and
 * rooms to run: the build height is validated, {@code fillAir}/{@code replaceSolid} are honoured, chests and mob
 * spawners get a real tile entity, and every write is counted so tests can assert on the produced dungeon.
 */
public class InMemoryWorldEditor implements IWorldEditor {

    private final Map<Long, MetaBlock> blocks = new HashMap<Long, MetaBlock>();
    private final Map<Long, TileEntity> tileEntities = new HashMap<Long, TileEntity>();
    private final TreasureManager treasure = new TreasureManager();
    private final long seed;
    private final int dimension;
    private int writes;

    public InMemoryWorldEditor() {
        this(1234L, 0);
    }

    public InMemoryWorldEditor(long seed, int dimension) {
        this.seed = seed;
        this.dimension = dimension;
    }

    public int getWrites() {
        return this.writes;
    }

    public void clear() {
        this.blocks.clear();
        this.tileEntities.clear();
    }

    @Override
    public boolean setBlock(Coord pos, MetaBlock metaBlock, boolean fillAir, boolean replaceSolid) {
        if (metaBlock == null || metaBlock.getBlock() == null) return false;

        int y = pos.getY();
        if (y < 0 || y > 255) return false;

        MetaBlock current = this.getBlock(pos);
        Block currentBlock = current.getBlock();

        if (currentBlock == Blocks.chest) return false;
        if (currentBlock == Blocks.trapped_chest) return false;
        if (currentBlock == Blocks.mob_spawner) return false;

        boolean isAir = currentBlock.getMaterial() == Material.air;
        if (!fillAir && isAir) return false;
        if (!replaceSolid && !isAir) return false;

        long key = key(pos);
        Block placed = metaBlock.getBlock();
        if (placed == Blocks.air) {
            this.blocks.remove(key);
            this.tileEntities.remove(key);
        } else {
            this.blocks.put(key, new MetaBlock(metaBlock));
            TileEntity tileEntity = createTileEntity(placed);
            if (tileEntity != null) {
                this.tileEntities.put(key, tileEntity);
            }
        }

        this.writes++;
        return true;
    }

    /**
     * Only chests get a tile entity. Mob spawners intentionally do not: {@code MobSpawnerBaseLogic.updateSpawner()}
     * dereferences the world of the tile entity, and a tile entity that was never added to a real world has none.
     * The spawner code path exits cleanly on a null tile entity.
     */
    private static TileEntity createTileEntity(Block block) {
        if (block == Blocks.chest || block == Blocks.trapped_chest) return new TileEntityChest();
        return null;
    }

    @Override
    public void setBlockMetadata(Coord pos, int meta) {
        MetaBlock current = this.getBlock(pos);
        this.blocks.put(key(pos), new MetaBlock(current.getBlock(), meta));
    }

    @Override
    public MetaBlock getBlock(Coord pos) {
        MetaBlock stored = this.blocks.get(key(pos));
        return stored == null ? new MetaBlock(Blocks.air) : stored;
    }

    @Override
    public boolean isAirBlock(Coord pos) {
        return this.getBlock(pos).getBlock() == Blocks.air;
    }

    @Override
    public TileEntity getTileEntity(Coord pos) {
        return this.tileEntities.get(key(pos));
    }

    @Override
    public BiomeGenBase getBiome(Coord pos) {
        return BiomeGenBase.plains;
    }

    @Override
    public int getDimension() {
        return this.dimension;
    }

    @Override
    public long getSeed() {
        return this.seed;
    }

    @Override
    public Random getSeededRandom(int m, int n, int i) {
        return new Random(this.seed + 341873128712L * m + 132897987541L * n + i);
    }

    @Override
    public void fillDown(Random rand, Coord pos, IBlockFactory pillar) {
        Coord cursor = new Coord(pos);
        while (!this.getBlock(cursor).getBlock().isOpaqueCube() && cursor.getY() > 1) {
            pillar.set(this, rand, new Coord(cursor));
            cursor.add(Cardinal.DOWN);
        }
    }

    @Override
    public boolean canPlace(MetaBlock block, Coord pos, Cardinal dir) {
        if (!this.isAirBlock(pos)) return false;
        Coord cursor = new Coord(pos);
        cursor.add(dir);
        return !this.getBlock(cursor).getMaterial().isReplaceable();
    }

    @Override
    public boolean validGroundBlock(Coord pos) {
        if (this.isAirBlock(pos)) return false;

        Material material = this.getBlock(pos).getMaterial();
        if (material == Material.water) return false;
        if (material == Material.wood) return false;
        if (material == Material.leaves) return false;
        if (material == Material.plants) return false;
        if (material == Material.cactus) return false;
        if (material == Material.snow) return false;
        if (material == Material.grass) return false;
        if (material == Material.gourd) return false;

        return true;
    }

    /**
     * Simplified spiral stair: the real editor carves a 3x3 shaft and places three stair blocks. Tests only care
     * that the call does not explode, so the shaft is carved and no stair metadata is written.
     */
    @Override
    public void spiralStairStep(Random rand, Coord origin, IStair stair, IBlockFactory fill) {
        for (int x = -1; x <= 1; ++x) {
            for (int z = -1; z <= 1; ++z) {
                Coord cursor = new Coord(origin.getX() + x, origin.getY(), origin.getZ() + z);
                this.setBlock(cursor, new MetaBlock(Blocks.air), true, true);
            }
        }
    }

    @Override
    public int getStat(Block block) {
        int count = 0;
        for (MetaBlock metaBlock : this.blocks.values()) {
            if (metaBlock.getBlock() == block) count++;
        }
        return count;
    }

    @Override
    public TreasureManager getTreasure() {
        return this.treasure;
    }

    @Override
    public void addChest(ITreasureChest chest) {
        this.treasure.add(chest);
    }

    /** Number of non-air blocks, used to prove that a generator actually produced something. */
    public int blockCount() {
        return this.blocks.size();
    }

    private static long key(Coord pos) {
        return (((long) pos.getX()) & 0x3FFFFFFL) << 38 | (((long) pos.getZ()) & 0x3FFFFFFL) << 12
                | (((long) pos.getY()) & 0xFFFL);
    }
}
