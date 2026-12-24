package greymerk.roguelike.test;

import org.junit.Assume;
import org.junit.BeforeClass;

/** Base class that tries to prepare the Minecraft registries before any test runs. */
public abstract class MinecraftTest {

    @BeforeClass
    public static void prepareMinecraft() {
        MinecraftBootstrap.tryBootstrap();
    }

    /**
     * Skips the calling test class when real blocks and items are unavailable. A plain JUnit JVM cannot run the 1.7.10
     * bootstrap pass (it needs the Forge {@code LaunchClassLoader}), so tests that place blocks call this first instead
     * of failing with a NullPointerException from an unregistered block.
     */
    protected static void requireMinecraft() {
        Assume.assumeTrue(
                "Minecraft blocks/items are not registered in this JVM (needs the Forge launch environment)",
                MinecraftBootstrap.tryBootstrap());
    }
}
