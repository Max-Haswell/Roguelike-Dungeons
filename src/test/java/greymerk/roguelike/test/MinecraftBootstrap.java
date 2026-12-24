package greymerk.roguelike.test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;

/**
 * Initialises the Minecraft block and item registries for the test JVM.
 * <p>
 * In 1.7.10 the {@code Blocks} and {@code Items} classes only hold fields: the objects are created and registered by
 * {@code net.minecraft.init.Bootstrap#func_151353_a()} (MCP name {@code register}). Outside of the game that pass never
 * runs, so every block and item field stays null and the generators cannot place a single block.
 * <p>
 * The entry point is called reflectively because the method is not public and its name depends on the mapping set;
 * {@code func_151354_b()} (the "register the rest" pass) is called as well, and {@code GameData.freezeData()} gives
 * the registries their {@code minecraft:} names, which the settings JSON relies on.
 */
public final class MinecraftBootstrap {

    private static boolean initialised;

    private MinecraftBootstrap() {}

    public static synchronized void ensure() {
        if (initialised) return;
        initialised = true;

        if (blocksReady()) {
            freezeNames();
            return;
        }

        invoke("net.minecraft.init.Bootstrap", "register", "func_151353_a");
        invoke("net.minecraft.init.Bootstrap", "func_151354_b");

        if (!blocksReady()) {
            throw new IllegalStateException(
                    "Minecraft registries are still empty: stone=" + Blocks.stone
                            + " chest="
                            + Blocks.chest
                            + " stick="
                            + Items.stick
                            + " attempts="
                            + FAILURES);
        }

        freezeNames();
    }

    /** Diagnostic helper: runs the registration pass without verifying anything. */
    static void attemptBootstrapOnly() {
        invoke("net.minecraft.init.Bootstrap", "register", "func_151353_a");
    }

    private static boolean blocksReady() {
        return Blocks.stone != null && Blocks.chest != null && Items.stick != null;
    }

    /** Gives the registries their "minecraft:" names; the mod looks blocks and items up by name in its JSON files. */
    private static void freezeNames() {
        if (Block.blockRegistry.getObject("minecraft:stone") != null
                && Item.itemRegistry.getObject("minecraft:stick") != null) {
            return;
        }

        invoke("cpw.mods.fml.common.registry.GameData", "freezeData");
    }

    private static final List<String> FAILURES = new ArrayList<String>();

    private static void invoke(String className, String... methodNames) {
        Class<?> type;
        try {
            type = Class.forName(className);
        } catch (Throwable t) {
            return;
        }

        for (String methodName : methodNames) {
            Method method;
            try {
                method = type.getDeclaredMethod(methodName);
            } catch (NoSuchMethodException ignored) {
                continue;
            }

            if (!Modifier.isStatic(method.getModifiers())) continue;

            try {
                method.setAccessible(true);
                method.invoke(null);
                return;
            } catch (Throwable t) {
                // A failing helper is not fatal by itself: ensure() verifies the registries afterwards.
                Throwable cause = t.getCause() == null ? t : t.getCause();
                FAILURES.add(className + "." + methodName + " -> " + cause.getClass().getSimpleName() + ": "
                        + cause.getMessage());
            }
        }
    }
}
