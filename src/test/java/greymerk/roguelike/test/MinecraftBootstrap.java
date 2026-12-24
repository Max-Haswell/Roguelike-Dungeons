package greymerk.roguelike.test;

import java.lang.reflect.Method;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;

/**
 * Initialises the Minecraft block and item registries for the test JVM.
 * <p>
 * In 1.7.10 the {@code Blocks} and {@code Items} classes only hold fields: the objects themselves are created and
 * registered by {@code net.minecraft.init.Bootstrap#func_151353_a()} (the static registration pass). Outside of the
 * game that pass never runs, so every block and item field stays null and the generators cannot place anything.
 * <p>
 * The registration entry point is called reflectively: the MCP name differs between mapping sets ({@code register}
 * vs {@code func_151353_a}), and the fallback below also covers the two direct registration helpers.
 */
public final class MinecraftBootstrap {

    private static boolean initialised;

    private MinecraftBootstrap() {}

    public static synchronized void ensure() {
        if (initialised) return;
        initialised = true;

        if (Block.blockRegistry.getObject("minecraft:stone") != null) return;

        invokeFirstAvailable(
                new String[] { "net.minecraft.init.Bootstrap" },
                new String[] { "register", "func_151353_a" });

        if (Block.blockRegistry.getObject("minecraft:stone") == null) {
            invokeFirstAvailable(
                    new String[] { "net.minecraft.init.Blocks" },
                    new String[] { "registerBlocks", "func_149711_a" });
            invokeFirstAvailable(
                    new String[] { "net.minecraft.init.Items" },
                    new String[] { "registerItems", "func_151394_a" });
        }

        if (Block.blockRegistry.getObject("minecraft:stone") == null) {
            throw new IllegalStateException("Minecraft registries are still empty, the block bootstrap did not run");
        }

        // touch the fields so a broken bootstrap fails here instead of deep inside the generators
        if (Blocks.stone == null || Blocks.chest == null || Items.stick == null) {
            throw new IllegalStateException("Minecraft bootstrap ran but the standard blocks/items are still null");
        }
    }

    private static void invokeFirstAvailable(String[] classNames, String[] methodNames) {
        for (String className : classNames) {
            Class<?> type;
            try {
                type = Class.forName(className);
            } catch (ClassNotFoundException e) {
                continue;
            }
            for (String methodName : methodNames) {
                try {
                    // getDeclaredMethod + setAccessible: func_151353_a is not public in every mapping set
                    Method method = type.getDeclaredMethod(methodName);
                    method.setAccessible(true);
                    method.invoke(null);
                    return;
                } catch (NoSuchMethodException ignored) {
                    // try the next name
                } catch (Exception e) {
                    throw new IllegalStateException("Failed to run " + className + "." + methodName, e);
                }
            }
        }
    }
}
