package greymerk.roguelike.test;

import org.junit.BeforeClass;

/** Base class that makes sure the Minecraft block/item registries exist before any test runs. */
public abstract class MinecraftTest {

    @BeforeClass
    public static void bootstrapMinecraft() {
        MinecraftBootstrap.ensure();
    }
}
