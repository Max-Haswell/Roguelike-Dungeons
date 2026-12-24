package greymerk.roguelike.test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;

/**
 * Tries to initialise the Minecraft block and item registries for the test JVM.
 * <p>
 * In 1.7.10 the {@code Blocks} and {@code Items} classes only hold fields; the objects are created by
 * {@code net.minecraft.init.Bootstrap} during the Forge launch. A plain JUnit JVM has no {@code LaunchClassLoader},
 * so that pass cannot run here and every block stays {@code null}. Tests that need real blocks therefore guard
 * themselves with {@link MinecraftTest#requireMinecraft()} and are skipped in such a JVM instead of failing.
 * <p>
 * The registration entry point is called reflectively because it is not public and its MCP name differs between
 * mapping sets.
 */
public final class MinecraftBootstrap {

    private static boolean attempted;
    private static boolean available;

    private MinecraftBootstrap() {}

    /** Attempts the bootstrap once and reports whether real blocks and items are usable. */
    public static synchronized boolean tryBootstrap() {
        if (attempted) return available;
        attempted = true;

        // The registration pass must run before any Blocks/Items field is touched: their static initialisers copy
        // the values out of the registries, so reading them too early freezes them at null.
        invoke("net.minecraft.init.Bootstrap", "register", "func_151353_a");
        available = fieldsReady();

        if (!available) {
            invoke("net.minecraft.init.Bootstrap", "func_151354_b");
            available = fieldsReady();
        }

        return available;
    }

    private static boolean fieldsReady() {
        return Blocks.stone != null && Blocks.chest != null && Items.stick != null;
    }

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
                // Not fatal: tryBootstrap() verifies the registries afterwards and the tests skip when they are empty.
            }
        }
    }
}
