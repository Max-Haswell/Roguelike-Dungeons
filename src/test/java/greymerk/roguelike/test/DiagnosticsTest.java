package greymerk.roguelike.test;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.world.biome.BiomeGenBase;

import org.junit.Test;

/**
 * Temporary diagnostic: reports what the Minecraft registries look like inside the test JVM. Fails on purpose so the
 * values show up in the check-run annotations.
 */
public class DiagnosticsTest extends MinecraftTest {

    @Test
    public void reportRegistryState() {
        StringBuilder report = new StringBuilder();
        report.append("Blocks.cobblestone=")
                .append(Blocks.cobblestone)
                .append(" | Blocks.chest=")
                .append(Blocks.chest)
                .append(" | Items.stick=")
                .append(Items.stick)
                .append(" | blockRegistry(minecraft:cobblestone)=")
                .append(Block.blockRegistry.getObject("minecraft:cobblestone"))
                .append(" | itemRegistry(minecraft:stick)=")
                .append(Item.itemRegistry.getObject("minecraft:stick"))
                .append(" | biome(plains)=")
                .append(BiomeGenBase.plains);

        throw new AssertionError(report.toString());
    }
}
