package greymerk.roguelike.test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;

import org.junit.Test;

/**
 * Temporary diagnostic: lists the registration entry points that actually exist in this Minecraft jar. Fails on
 * purpose so the values show up in the check-run annotations.
 */
public class DiagnosticsTest {

    @Test
    public void reportBootstrapEntryPoints() {
        List<String> report = new ArrayList<String>();
        report.add("Bootstrap: " + staticMethods("net.minecraft.init.Bootstrap"));
        report.add("Blocks: " + staticMethods("net.minecraft.init.Blocks"));
        report.add("Items: " + staticMethods("net.minecraft.init.Items"));
        report.add("GameData: " + staticMethods("cpw.mods.fml.common.registry.GameData"));
        report.add("values: stone=" + Blocks.stone + " stick=" + Items.stick);

        throw new AssertionError(join(report, 3));
    }

    private static String join(List<String> parts, int limit) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < parts.size(); i += limit) {
            if (builder.length() > 0) builder.append(" || ");
            for (int j = i; j < Math.min(i + limit, parts.size()); ++j) {
                if (j > i) builder.append(" ; ");
                builder.append(parts.get(j));
            }
        }
        String text = builder.toString();
        return text.length() > 850 ? text.substring(0, 850) : text;
    }

    private static String staticMethods(String className) {
        Class<?> type;
        try {
            type = Class.forName(className);
        } catch (Throwable t) {
            return "<missing: " + t.getClass().getSimpleName() + ">";
        }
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
