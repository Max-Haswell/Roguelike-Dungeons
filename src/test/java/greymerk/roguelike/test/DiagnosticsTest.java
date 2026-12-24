package greymerk.roguelike.test;

import java.lang.reflect.Method;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;

import org.junit.Test;

/** Temporary diagnostic. */
public class DiagnosticsTest {

    @Test
    public void probe() {
        String invokeResult = invokeQuietly("net.minecraft.init.Bootstrap", "func_151353_a");
        String invokeResult2 = invokeQuietly("net.minecraft.init.Bootstrap", "func_151354_b");

        String report = "register=" + invokeResult
                + " isRegistered="
                + invokeResult2
                + " registryName(stone)="
                + Block.blockRegistry.getObject("minecraft:stone")
                + " registryId(1)="
                + Block.blockRegistry.getObjectById(1)
                + " Blocks.stone="
                + Blocks.stone
                + " Items.stick="
                + Items.stick
                + " itemRegistry(stick)="
                + Item.itemRegistry.getObject("minecraft:stick");

        throw new AssertionError(report);
    }

    private static String invokeQuietly(String className, String methodName) {
        try {
            Class<?> type = Class.forName(className);
            Method method = type.getDeclaredMethod(methodName);
            method.setAccessible(true);
            Object result = method.invoke(null);
            return "ok(" + result + ")";
        } catch (Throwable t) {
            Throwable cause = t.getCause() == null ? t : t.getCause();
            return cause.getClass().getSimpleName() + ": " + cause.getMessage();
        }
    }
}
