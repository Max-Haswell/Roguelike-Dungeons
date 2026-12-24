package greymerk.roguelike.worldgen;

import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import net.minecraft.tileentity.TileEntityMobSpawner;

import com.google.gson.JsonObject;

import greymerk.roguelike.util.JsonNBT;
import greymerk.roguelike.util.Log;

public class Spawnable {

    private boolean equip;
    private String name;
    private NBTTagCompound meta;

    public Spawnable(JsonObject data) {
        // A spawn entry without "name" used to NPE and took the whole spawner settings block with it.
        name = data.has("name") ? data.get("name").getAsString() : null;
        equip = data.has("equip") ? data.get("equip").getAsBoolean() : true;
        if (data.has("meta")) {
            this.meta = JsonNBT.jsonToCompound(data.get("meta"));
        }
    }

    public void generate(IWorldEditor editor, Random rand, Coord cursor, int level) {

        if (this.name == null) {
            Log.LOGGER.error("Spawner entry without a \"name\" in settings, skipping the spawner");
            return;
        }

        if (!new MetaBlock(Blocks.mob_spawner).set(editor, cursor)) return;

        TileEntityMobSpawner spawner = (TileEntityMobSpawner) editor.getTileEntity(cursor);

        if (spawner == null) return;

        MobSpawnerBaseLogic logic = spawner.func_145881_a();
        logic.setEntityName(this.name);

        if (meta == null) {
            if (equip) Spawner.setRoguelike(logic, level, this.name);
            return;
        }

        Spawner.setMeta(logic, meta);
    }
}
