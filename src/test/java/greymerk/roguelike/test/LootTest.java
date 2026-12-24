package greymerk.roguelike.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Random;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import org.junit.BeforeClass;
import org.junit.Test;

import com.google.gson.JsonParser;

import greymerk.roguelike.treasure.Treasure;
import greymerk.roguelike.treasure.TreasureManager;
import greymerk.roguelike.treasure.loot.LootRuleManager;
import greymerk.roguelike.treasure.loot.WeightedRandomLoot;
import greymerk.roguelike.util.WeightedChoice;
import greymerk.roguelike.worldgen.Coord;
import greymerk.roguelike.worldgen.MetaBlock;
import greymerk.roguelike.worldgen.blocks.BlockType;

public class LootTest extends MinecraftTest {

    @BeforeClass
    public static void requireWorld() {
        requireMinecraft();
    }

    private final Random rand = new Random(7L);

    /**
     * Regression test: the (type, level) overload had no empty-list guard, so a loot rule that targeted a chest
     * type missing from the level threw IllegalArgumentException from rand.nextInt(0).
     */
    @Test
    public void addingLootToMissingChestsIsANoOp() {
        TreasureManager manager = new TreasureManager();

        manager.addItem(rand, Treasure.SMITH, 3, new WeightedChoice<ItemStack>(new ItemStack(Items.stick), 1), 5);
        manager.addItem(rand, Treasure.ARMOUR, 0, new WeightedChoice<ItemStack>(new ItemStack(Items.stick), 1), 5);
        manager.addItemToAll(rand, Treasure.ARMOUR, 0, new WeightedChoice<ItemStack>(new ItemStack(Items.stick), 1), 5);
    }

    /**
     * Regression test: a chest that could not be placed used to be returned anyway, with a null inventory.
     */
    @Test
    public void failedChestPlacementReturnsNull() {
        InMemoryWorldEditor editor = new InMemoryWorldEditor();

        // y = 300 is outside of the build height, so the block write is refused
        assertNull(Treasure.generate(editor, rand, new Coord(0, 300, 0), Treasure.ARMOUR, 0));
        assertEquals(0, editor.getTreasure().getChests().size());
    }

    @Test
    public void placedChestIsRegisteredWithTheEditor() {
        InMemoryWorldEditor editor = new InMemoryWorldEditor();

        assertNotNull(Treasure.generate(editor, rand, new Coord(0, 60, 0), Treasure.ARMOUR, 2));
        assertEquals(1, editor.getTreasure().getChests().size());
        assertTrue(editor.getTreasure().getChests().get(0).getSize() > 0);
    }

    @Test
    public void stackSizeHandlesMinEqualsMax() {
        WeightedRandomLoot fixed = new WeightedRandomLoot(Items.stick, 0, 4, 4, 1);

        for (int i = 0; i < 50; ++i) {
            ItemStack stack = fixed.get(rand);
            assertNotNull(stack);
            assertEquals(4, stack.stackSize);
        }
    }

    @Test
    public void stackSizeStaysInRange() {
        WeightedRandomLoot ranged = new WeightedRandomLoot(Items.stick, 0, 2, 5, 1);

        for (int i = 0; i < 200; ++i) {
            int size = ranged.get(rand).stackSize;
            assertTrue("stack size " + size + " out of range", size >= 2 && size <= 5);
        }
    }

    /** Regression test: mandatory keys must produce a readable error instead of a NullPointerException. */
    @Test
    public void lootRuleWithoutLevelFailsWithAReadableMessage() {
        String json = "[{\"loot\": [{\"data\": {\"name\": \"minecraft:stick\"}}], "
                + "\"type\": \"ARMOUR\", \"each\": true, \"quantity\": 1}]";

        try {
            new LootRuleManager(new JsonParser().parse(json));
            fail("expected an IllegalArgumentException for the missing level");
        } catch (IllegalArgumentException e) {
            assertTrue("message should name the key: " + e.getMessage(), e.getMessage().contains("level"));
        }
    }

    @Test
    public void validLootRuleLoads() {
        String json = "[{\"loot\": [{\"data\": {\"name\": \"minecraft:stick\"}}], \"level\": 0, "
                + "\"type\": \"ARMOUR\", \"each\": true, \"quantity\": 1}]";

        LootRuleManager manager = new LootRuleManager(new JsonParser().parse(json));

        assertEquals("1", manager.toString());
    }

    @Test
    public void blockLookupAlwaysReturnsABlock() {
        MetaBlock block = BlockType.get(BlockType.COBBLESTONE);
        assertNotNull(block.getBlock());
    }
}
