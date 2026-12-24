package greymerk.roguelike.test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;

import org.junit.Test;

/** Temporary diagnostic: what do Block/Item offer, and does calling Bootstrap.register fill anything? */
public class DiagnosticsTest {

    @Test
    public void reportRegistrationApi() {
        String before = "blocksList1=" + safe(Boolean.toString(Blocks.blocksList[1] != null))
                + " registrySize="
                + safe(Integer.toString(Block.blockRegistry.getObject("minecraft:stone") == null ? -1 : 1));

        MinecraftBootstrap.attemptBootstrapOnly();

        String after = "stone=" + Blocks.stone
                + " blocksList1="
                + (Blocks.blocksList[1] == null ? "null" : "set")
                + " registry1="
                + Block.blockRegistry.getObjectById(1)
                + " itemsSize="
                + Item.itemRegistry.getObjectById(1);

        throw new AssertionError(
                "Block: " + staticMethods(Block.class) + " || Item: " + staticMethods(Item.class) + " || before: "
                        + before + " || after: " + after);
    }

    private static String safe(String value) {
        return value;
    }

    private static String staticMethods(Class<?> type) {
        StringBuilder names = new StringBuilder();
        for (Method method : type.getDeclaredMethods()) {
            if (!Modifier.isStatic(method.getModifiers())) continue;
            if (method.getParameterTypes().length != 0) continue;
            if (names.length() > 0) names.append(",");
            names.append(method.getName());
        }
        return names.length() == 0 ? "<none>" : names.toString();
    }
}
