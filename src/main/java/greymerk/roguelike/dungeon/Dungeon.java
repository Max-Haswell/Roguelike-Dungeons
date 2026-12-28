package greymerk.roguelike.dungeon;

import java.util.List;
import java.util.Random;

import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

import greymerk.roguelike.Roguelike;
import greymerk.roguelike.config.RogueConfig;
import greymerk.roguelike.dungeon.settings.ISettings;
import greymerk.roguelike.dungeon.settings.SettingsResolver;
import greymerk.roguelike.treasure.ITreasureChest;
import greymerk.roguelike.treasure.Treasure;
import greymerk.roguelike.treasure.TreasureManager;
import greymerk.roguelike.treasure.loot.Book;
import greymerk.roguelike.treasure.loot.ILoot;
import greymerk.roguelike.treasure.loot.Loot;
import greymerk.roguelike.util.Log;
import greymerk.roguelike.util.WeightedChoice;
import greymerk.roguelike.worldgen.Cardinal;
import greymerk.roguelike.worldgen.Coord;
import greymerk.roguelike.worldgen.IWorldEditor;
import greymerk.roguelike.worldgen.shapes.RectSolid;

public class Dungeon implements IDungeon {

    private static volatile SettingsResolver settingsResolver;

    private DungeonGenerator generator;
    private Coord pos;
    private IWorldEditor editor;

    /**
     * Lazily creates the settings resolver. Settings are read from disk on first use instead of from a static
     * initializer, so that class loading never performs I/O (and can never fail with ExceptionInInitializerError).
     */
    public static SettingsResolver getSettingsResolver() {
        SettingsResolver resolver = settingsResolver;
        if (resolver == null) {
            synchronized (Dungeon.class) {
                resolver = settingsResolver;
                if (resolver == null) {
                    resolver = new SettingsResolver();
                    settingsResolver = resolver;
                }
            }
        }
        return resolver;
    }

    /** Re-reads the settings directory. Used by the /roguelike settings reload command. */
    public static void initResolver() {
        settingsResolver = new SettingsResolver();
    }

    public Dungeon(IWorldEditor editor) {
        this.generator = new DungeonGenerator();
        this.editor = editor;
    }

    public void generateNear(Random rand, int x, int z) {
        int attempts = 50;

        for (int i = 0; i < attempts; i++) {
            Coord location = getNearbyCoord(rand, x, z, 40, 100);

            if (!validLocation(rand, location.getX(), location.getZ())) continue;

            ISettings setting = getSettingsResolver().getSettings(editor, rand, location);

            if (setting == null) {
                // Another of the candidate positions can be inside a biome the settings do allow, so this has to
                // be a "next attempt" rather than "give up": the loop already limits the number of tries.
                Log.LOGGER.debug(
                        "No dungeon setting available at {},{} - trying another position",
                        location.getX(),
                        location.getZ());
                continue;
            }

            generate(setting, location.getX(), location.getZ());
            return;
        }
    }

    public void generate(ISettings settings, int inX, int inZ) {
        generator.generate(editor, settings, inX, inZ);
        this.pos = new Coord(inX, 50, inZ);

        Random rand = getRandom(editor, this.pos.getX(), this.pos.getZ());
        TreasureManager treasure = editor.getTreasure();
        ILoot loot = Loot.getLoot();
        settings.getLootRules().process(rand, loot, treasure);

        Book book = new Book("Greymerk", "Statistics");
        book.addPage(
                "~Architect's Resource Notes~\n\n" + "StoneBrick: "
                        + editor.getStat(Blocks.stonebrick)
                        + "\n"
                        + "Cobblestone: "
                        + editor.getStat(Blocks.cobblestone)
                        + "\n"
                        + "Logs: "
                        + (editor.getStat(Blocks.log) + editor.getStat(Blocks.log2))
                        + "\n"
                        + "Iron Bars: "
                        + editor.getStat(Blocks.iron_bars)
                        + "\n"
                        + "Chests: "
                        + (editor.getStat(Blocks.chest) + editor.getStat(Blocks.trapped_chest))
                        + "\n"
                        + "Mob Spawners: "
                        + editor.getStat(Blocks.mob_spawner)
                        + "\n"
                        + "TNT: "
                        + editor.getStat(Blocks.tnt)
                        + "\n"
                        + "\n-Greymerk");
        book.addPage(
                "Roguelike Dungeons " + Roguelike.version
                        + "\n"
                        + "April 16th 2016\n\n"
                        + "Credits\n\n"
                        + "Author: Greymerk\n\n"
                        + "Bits: Drainedsoul\n\n"
                        + "Ideas: Eniko @enichan");
        treasure.addItemToAll(rand, Treasure.STARTER, new WeightedChoice<ItemStack>(book.get(), 1), 1);
    }

    public static boolean canSpawnInChunk(int chunkX, int chunkZ, IWorldEditor editor) {

        if (!RogueConfig.getBoolean(RogueConfig.DONATURALSPAWN)) {
            return false;
        }

        int frequency = RogueConfig.getInt(RogueConfig.SPAWNFREQUENCY);
        int min = 8 * frequency / 10;
        int max = 32 * frequency / 10;

        min = min < 2 ? 2 : min;
        max = max < 8 ? 8 : max;

        int tempX = chunkX < 0 ? chunkX - (max - 1) : chunkX;
        int tempZ = chunkZ < 0 ? chunkZ - (max - 1) : chunkZ;

        int m = tempX / max;
        int n = tempZ / max;

        Random r = editor.getSeededRandom(m, n, 10387312);

        m *= max;
        n *= max;

        m += r.nextInt(max - min);
        n += r.nextInt(max - min);

        if (!(chunkX == m && chunkZ == n)) {
            return false;
        }

        return true;
    }

    public void spawnInChunk(Random rand, int chunkX, int chunkZ) {

        // The dimension is checked before any location, as testing one can generate its chunk
        if (Dungeon.canSpawnInChunk(chunkX, chunkZ, editor)
                && getSettingsResolver().canSpawnInDimension(editor.getDimension())) {
            generateInChunk(rand, chunkX, chunkZ);
        }
    }

    /**
     * Generates a dungeon for a chunk that already passed the spawn checks. Used by the deferred generation queue,
     * which validates the chunk while it is being populated but builds the dungeon later, from the world tick.
     */
    public void generateInChunk(Random rand, int chunkX, int chunkZ) {
        generateNear(rand, chunkX * 16 + 4, chunkZ * 16 + 4);
    }

    public static int getLevel(int y) {

        if (y < 15) return 4;
        if (y < 25) return 3;
        if (y < 35) return 2;
        if (y < 45) return 1;
        return 0;
    }

    public boolean validLocation(Random rand, int x, int z) {

        BiomeGenBase biome = editor.getBiome(new Coord(x, 0, z));
        if (biome == null) return false;
        Type[] biomeType = BiomeDictionary.getTypesForBiome(biome);
        Type[] invalidBiomes = new Type[] { BiomeDictionary.Type.RIVER, BiomeDictionary.Type.BEACH,
                BiomeDictionary.Type.MUSHROOM, BiomeDictionary.Type.OCEAN };

        for (Type invalid : invalidBiomes) {
            for (Type type : biomeType) {
                if (type == invalid) return false;
            }
        }

        int upperLimit = Math.min(255, Math.max(16, RogueConfig.getInt(RogueConfig.UPPERLIMIT)));
        int lowerLimit = Math.max(0, Math.min(upperLimit - 8, RogueConfig.getInt(RogueConfig.LOWERLIMIT)));

        Coord cursor = new Coord(x, upperLimit, z);

        if (!editor.isAirBlock(cursor)) {
            return false;
        }

        while (!editor.validGroundBlock(cursor)) {
            cursor.add(Cardinal.DOWN);
            if (cursor.getY() < lowerLimit) return false;
            if (editor.getBlock(cursor).getMaterial() == Material.water) return false;
        }

        for (Coord c : new RectSolid(
                new Coord(x - 4, cursor.getY() + 4, z - 4),
                new Coord(x + 4, cursor.getY() + 4, z + 4))) {
            if (editor.validGroundBlock(c)) {
                return false;
            }
        }

        int airCount = 0;
        for (Coord c : new RectSolid(
                new Coord(x - 4, cursor.getY() - 3, z - 4),
                new Coord(x + 4, cursor.getY() - 3, z + 4))) {
            if (!editor.validGroundBlock(c)) {
                airCount++;
            }
            if (airCount > 8) {
                return false;
            }
        }

        return true;
    }

    public static Coord getNearbyCoord(Random rand, int x, int z, int min, int max) {

        int distance = min + rand.nextInt(max - min);

        double angle = rand.nextDouble() * 2 * Math.PI;

        int xOffset = (int) (Math.cos(angle) * distance);
        int zOffset = (int) (Math.sin(angle) * distance);

        Coord nearby = new Coord(x + xOffset, 0, z + zOffset);
        return nearby;
    }

    public static Random getRandom(IWorldEditor editor, int x, int z) {
        // Mix the coordinates into the world seed. The previous seed * x * z produced seed 0 for every dungeon on
        // the x/z axes, identical seeds for mirrored coordinates and lost all entropy through overflow.
        long seed = editor.getSeed() + 341873128712L * x + 132897987541L * z;
        return new Random(seed);
    }

    @Override
    public List<ITreasureChest> getChests() {
        return this.editor.getTreasure().getChests();
    }

    public Coord getPosition() throws Exception {
        if (this.pos == null) {
            throw new Exception("Dungeon not yet generated");
        }
        return this.pos;
    }
}
