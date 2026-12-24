package greymerk.roguelike.config;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.Tuple;

import greymerk.roguelike.util.Log;

public enum RogueConfig {

    DONATURALSPAWN,
    LEVELRANGE,
    LEVELMAXROOMS,
    LEVELSCATTER,
    SPAWNFREQUENCY,
    GENEROUS,
    MOBDROPS,
    DIMENSIONWL,
    DIMENSIONBL,
    PRECIOUSBLOCKS,
    LOOTING,
    DONOVELTYSPAWN,
    UPPERLIMIT,
    LOWERLIMIT,
    ROGUESPAWNERS,
    DEFERREDGENERATION;

    public static final String configDirName = "config/roguelike_dungeons";
    public static final String configFileName = "roguelike.cfg";

    private static ConfigFile instance = null;

    // Declared before the static initializer below: init() sets this flag, and a later declaration would reset it.
    private static boolean loadAttempted = false;

    static {
        init();
    }

    public static String getName(RogueConfig option) {
        switch (option) {
            case DONATURALSPAWN:
                return "doNaturalSpawn";
            case DONOVELTYSPAWN:
                return "doNoveltySpawn";
            case LEVELRANGE:
                return "levelRange";
            case LEVELMAXROOMS:
                return "levelMaxRooms";
            case LEVELSCATTER:
                return "levelScatter";
            case SPAWNFREQUENCY:
                return "spawnFrequency";
            case GENEROUS:
                return "generous";
            case DIMENSIONWL:
                return "dimensionWL";
            case DIMENSIONBL:
                return "dimensionBL";
            case PRECIOUSBLOCKS:
                return "preciousBlocks";
            case LOOTING:
                return "looting";
            case UPPERLIMIT:
                return "upperLimit";
            case LOWERLIMIT:
                return "lowerLimit";
            case ROGUESPAWNERS:
                return "rogueSpawners";
            case DEFERREDGENERATION:
                return "deferDungeonGeneration";
            default:
                return null;
        }
    }

    public static Tuple getDefault(RogueConfig option) {
        switch (option) {
            case DONATURALSPAWN:
                return new Tuple(getName(option), true);
            case DONOVELTYSPAWN:
                return new Tuple(getName(option), true);
            case LEVELRANGE:
                return new Tuple(getName(option), 80);
            case LEVELMAXROOMS:
                return new Tuple(getName(option), 30);
            case LEVELSCATTER:
                return new Tuple(getName(option), 10);
            case SPAWNFREQUENCY:
                return new Tuple(getName(option), 10);
            case GENEROUS:
                return new Tuple(getName(option), true);
            case DIMENSIONWL:
                List<Integer> wl = new ArrayList<Integer>();
                wl.add(0);
                return new Tuple(getName(option), wl);
            case DIMENSIONBL:
                return new Tuple(getName(option), new ArrayList<Integer>());
            case PRECIOUSBLOCKS:
                return new Tuple(getName(option), true);
            case LOOTING:
                return new Tuple(getName(option), 0.085D);
            case UPPERLIMIT:
                return new Tuple(getName(option), 100);
            case LOWERLIMIT:
                return new Tuple(getName(option), 60);
            case ROGUESPAWNERS:
                return new Tuple(getName(option), true);
            case DEFERREDGENERATION:
                return new Tuple(getName(option), true);
            default:
                return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static void setDefaults() {
        if (!instance.ContainsKey(getName(DONATURALSPAWN)))
            setBoolean(DONATURALSPAWN, (Boolean) getDefault(DONATURALSPAWN).getSecond());
        if (!instance.ContainsKey(getName(DONOVELTYSPAWN)))
            setBoolean(DONOVELTYSPAWN, (Boolean) getDefault(DONOVELTYSPAWN).getSecond());
        if (!instance.ContainsKey(getName(LEVELRANGE)))
            setInt(LEVELRANGE, (Integer) getDefault(LEVELRANGE).getSecond());
        if (!instance.ContainsKey(getName(LEVELMAXROOMS)))
            setInt(LEVELMAXROOMS, (Integer) getDefault(LEVELMAXROOMS).getSecond());
        if (!instance.ContainsKey(getName(LEVELSCATTER)))
            setInt(LEVELSCATTER, (Integer) getDefault(LEVELSCATTER).getSecond());
        if (!instance.ContainsKey(getName(SPAWNFREQUENCY)))
            setInt(SPAWNFREQUENCY, (Integer) getDefault(SPAWNFREQUENCY).getSecond());
        if (!instance.ContainsKey(getName(GENEROUS))) setBoolean(GENEROUS, (Boolean) getDefault(GENEROUS).getSecond());
        if (!instance.ContainsKey(getName(DIMENSIONWL)))
            setIntList(DIMENSIONWL, (List<Integer>) getDefault(DIMENSIONWL).getSecond());
        if (!instance.ContainsKey(getName(DIMENSIONBL)))
            setIntList(DIMENSIONBL, (List<Integer>) getDefault(DIMENSIONBL).getSecond());
        if (!instance.ContainsKey(getName(PRECIOUSBLOCKS)))
            setBoolean(PRECIOUSBLOCKS, (Boolean) getDefault(PRECIOUSBLOCKS).getSecond());
        if (!instance.ContainsKey(getName(LOOTING))) setDouble(LOOTING, (Double) getDefault(LOOTING).getSecond());
        if (!instance.ContainsKey(getName(UPPERLIMIT)))
            setInt(UPPERLIMIT, (Integer) getDefault(UPPERLIMIT).getSecond());
        if (!instance.ContainsKey(getName(LOWERLIMIT)))
            setInt(LOWERLIMIT, (Integer) getDefault(LOWERLIMIT).getSecond());
        if (!instance.ContainsKey(getName(ROGUESPAWNERS)))
            setBoolean(ROGUESPAWNERS, (Boolean) getDefault(ROGUESPAWNERS).getSecond());
        if (!instance.ContainsKey(getName(DEFERREDGENERATION)))
            setBoolean(DEFERREDGENERATION, (Boolean) getDefault(DEFERREDGENERATION).getSecond());
    }

    public static double getDouble(RogueConfig option) {
        reload(false);
        Tuple def = getDefault(option);
        if (instance == null) return (Double) def.getSecond();
        return instance.GetDouble(getName(option), (Double) def.getSecond());
    }

    public static void setDouble(RogueConfig option, double value) {
        reload(false);
        if (instance == null) return;
        instance.Set(getName(option), value);
    }

    public static boolean getBoolean(RogueConfig option) {
        reload(false);
        Tuple def = getDefault(option);
        if (instance == null) return (Boolean) def.getSecond();
        return instance.GetBoolean(getName(option), (Boolean) def.getSecond());
    }

    public static void setBoolean(RogueConfig option, Boolean value) {
        reload(false);
        if (instance == null) return;
        instance.Set(getName(option), value);
    }

    public static int getInt(RogueConfig option) {
        reload(false);
        Tuple def = getDefault(option);
        if (instance == null) return (Integer) def.getSecond();
        return clamp(option, instance.GetInteger(getName(option), (Integer) def.getSecond()));
    }

    public static void setInt(RogueConfig option, int value) {
        reload(false);
        if (instance == null) return;
        instance.Set(getName(option), clamp(option, value));
    }

    @SuppressWarnings("unchecked")
    public static List<Integer> getIntList(RogueConfig option) {
        reload(false);
        Tuple def = getDefault(option);
        if (instance == null) return new ArrayList<Integer>((List<Integer>) def.getSecond());
        return instance.GetListInteger(getName(option), (ArrayList<Integer>) def.getSecond());
    }

    public static void setIntList(RogueConfig option, List<Integer> value) {
        reload(false);
        if (instance == null) return;
        instance.Set(getName(option), value);
    }

    /**
     * Clamps values that the dungeon generator cannot cope with. Previously a hand edited config could set e.g.
     * levelMaxRooms to 1 and hang the server inside the layout generator.
     */
    private static int clamp(RogueConfig option, int value) {
        switch (option) {
            case LEVELMAXROOMS:
                return Math.max(2, value);
            case LEVELRANGE:
                return Math.max(8, value);
            case LEVELSCATTER:
                return Math.max(1, value);
            case SPAWNFREQUENCY:
                return Math.max(1, value);
            case UPPERLIMIT:
                return Math.min(255, Math.max(16, value));
            case LOWERLIMIT:
                return Math.min(255, Math.max(0, value));
            default:
                return value;
        }
    }

    private static void init() {

        loadAttempted = true;

        // make sure the directory and the file exist
        File configDir = new File(configDirName);
        if (!configDir.exists() && !configDir.mkdirs()) {
            Log.LOGGER.error("Could not create config directory {}", configDir.getAbsolutePath());
        }

        File cfile = new File(configDirName + "/" + configFileName);

        if (!cfile.exists()) {
            try {
                if (!cfile.createNewFile()) {
                    Log.LOGGER.error("Could not create config file {}", cfile.getAbsolutePath());
                }
            } catch (IOException e) {
                Log.LOGGER.error("Could not create config file {}", cfile.getAbsolutePath(), e);
            }
        }

        // read in configs
        try {
            instance = new ConfigFile(configDirName + "/" + configFileName, new INIParser());
        } catch (Exception e) {
            Log.LOGGER.error("Could not read {}", cfile.getAbsolutePath(), e);
            instance = null;
            return;
        }

        setDefaults();

        try {
            instance.Write();
        } catch (Exception e) {
            Log.LOGGER.error("Could not write {}", cfile.getAbsolutePath(), e);
        }
    }

    public static void reload(boolean force) {
        // Only try to load once per game session unless a reload was requested explicitly; a broken file used
        // to be re-read (and its stack trace re-printed) on every single config lookup.
        if (force || !loadAttempted) {
            init();
        }
    }

}
