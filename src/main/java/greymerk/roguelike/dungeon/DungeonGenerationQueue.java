package greymerk.roguelike.dungeon;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import greymerk.roguelike.util.Log;
import greymerk.roguelike.worldgen.WorldEditor;

/**
 * Defers the actual dungeon construction out of chunk population.
 * <p>
 * A dungeon is up to ~160 blocks wide while the generator is invoked for a single chunk, so building it inside the
 * populate pass touches dozens of neighbouring, not yet loaded chunks. That causes recursive chunk generation
 * (cascading worldgen lag), can overflow the stack and lets terrain generation overwrite the dungeon again.
 * <p>
 * The cheap, deterministic "should there be a dungeon here" check stays in the chunk generator; the expensive part
 * is queued and executed from the world tick, one dungeon per tick.
 */
public class DungeonGenerationQueue {

    /** Upper bound so a pregenerator cannot make the queue grow without limit. */
    private static final int MAX_QUEUED = 512;

    /** Dungeons built per world tick. Each one is still a heavy synchronous operation. */
    private static final int MAX_DUNGEONS_PER_TICK = 1;

    private static final Deque<Task> PENDING = new ArrayDeque<Task>();

    private static final class Task {

        private final World world;
        private final int chunkX;
        private final int chunkZ;

        private Task(World world, int chunkX, int chunkZ) {
            this.world = world;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
        }

        private void generate() {
            if (world.provider == null) return;

            WorldEditor editor = new WorldEditor(world);
            Dungeon dungeon = new Dungeon(editor);
            Random rand = new Random(
                    world.getSeed() + 341873128712L * chunkX + 132897987541L * chunkZ);

            dungeon.generateInChunk(rand, chunkX, chunkZ);
        }
    }

    public static void enqueue(World world, int chunkX, int chunkZ) {
        if (world == null || world.isRemote) return;

        synchronized (PENDING) {
            if (PENDING.size() >= MAX_QUEUED) {
                Log.LOGGER.warn(
                        "Dungeon queue is full ({} entries), skipping dungeon at chunk {},{}",
                        MAX_QUEUED,
                        chunkX,
                        chunkZ);
                return;
            }

            PENDING.addLast(new Task(world, chunkX, chunkZ));
        }
    }

    /**
     * Drops the dungeons still queued for a world that is going away. Without this the static queue kept the
     * unloaded {@link World} reachable (a leak across world reloads) and its tasks could never run.
     */
    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world == null) return;

        synchronized (PENDING) {
            Iterator<Task> it = PENDING.iterator();
            while (it.hasNext()) {
                if (it.next().world == event.world) {
                    it.remove();
                }
            }
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.world == null || event.world.isRemote) return;

        List<Task> batch = new ArrayList<Task>(MAX_DUNGEONS_PER_TICK);

        // Only hold the lock while draining the queue; generation itself must not block chunk generator threads.
        synchronized (PENDING) {
            Iterator<Task> it = PENDING.iterator();
            while (it.hasNext() && batch.size() < MAX_DUNGEONS_PER_TICK) {
                Task task = it.next();
                if (task.world != event.world) continue;
                it.remove();
                batch.add(task);
            }
        }

        for (Task task : batch) {
            try {
                task.generate();
            } catch (Exception e) {
                Log.LOGGER.error("Failed to generate dungeon at chunk {},{}", task.chunkX, task.chunkZ, e);
            }
        }
    }
}
