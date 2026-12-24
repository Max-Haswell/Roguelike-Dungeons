package greymerk.roguelike;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import greymerk.roguelike.treasure.loot.Loot;

public class EntityJoinWorld {

    /** Marker stored in Forge's per-entity data, written by roguelike spawners. */
    public static final String ROGUELIKE_LEVEL_TAG = "RoguelikeLevel";

    /** Legacy marker: potion id 4 (mining fatigue) used by spawners created before the NBT marker existed. */
    private static final int LEGACY_MARKER_POTION_ID = 4;

    @SubscribeEvent
    public void OnEntityJoinWorld(EntityJoinWorldEvent event) {

        // The event also fires on the client. Equipping mobs there is pure waste (and touches the config files).
        if (event.world == null || event.world.isRemote) return;

        // slimes do not extend EntityMob for some reason
        if (!(event.entity instanceof EntityMob || event.entity instanceof EntitySlime)) {
            return;
        }

        int level = getDungeonLevel((EntityLiving) event.entity);

        if (level <= 0) return;

        Loot.addEquipment(event.world, level, event.entity);
    }

    /**
     * Reads the dungeon level the mob was spawned with. The NBT marker is preferred because it cannot collide with
     * potion effects granted by other mods; the legacy potion marker is still honoured for old spawners.
     */
    private int getDungeonLevel(EntityLiving mob) {
        NBTTagCompound data = mob.getEntityData();

        if (data != null && data.hasKey(ROGUELIKE_LEVEL_TAG)) {
            return data.getInteger(ROGUELIKE_LEVEL_TAG);
        }

        for (Object buff : mob.getActivePotionEffects()) {
            PotionEffect effect = (PotionEffect) buff;
            if (effect.getPotionID() == LEGACY_MARKER_POTION_ID) {
                return effect.getAmplifier();
            }
        }

        return -1;
    }
}
