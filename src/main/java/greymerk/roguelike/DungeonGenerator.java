package greymerk.roguelike;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;

import cpw.mods.fml.common.IWorldGenerator;
import greymerk.roguelike.config.RogueConfig;
import greymerk.roguelike.dungeon.Dungeon;
import greymerk.roguelike.dungeon.DungeonGenerationQueue;
import greymerk.roguelike.dungeon.IDungeon;
import greymerk.roguelike.worldgen.WorldEditor;

public class DungeonGenerator implements IWorldGenerator {

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator,
            IChunkProvider chunkProvider) {

        if (world == null) return;

        WorldEditor editor = new WorldEditor(world);

        if (shouldDefer(world)) {
            // Only the cheap deterministic check runs while the chunk is being populated. Building the dungeon here
            // would write into neighbouring, not yet generated chunks and trigger cascading chunk generation.
            if (Dungeon.canSpawnInChunk(chunkX, chunkZ, editor)
                    && Dungeon.getSettingsResolver().canSpawnInDimension(world.provider.dimensionId)) {
                DungeonGenerationQueue.enqueue(world, chunkX, chunkZ);
            }
            return;
        }

        IDungeon dungeon = new Dungeon(editor);
        dungeon.spawnInChunk(random, chunkX, chunkZ);
    }

    private static boolean shouldDefer(World world) {
        return !world.isRemote && RogueConfig.getBoolean(RogueConfig.DEFERREDGENERATION);
    }
}
