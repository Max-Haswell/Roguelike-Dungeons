package greymerk.roguelike.dungeon.settings;

import java.util.Random;

import com.google.gson.JsonObject;

import greymerk.roguelike.config.RogueConfig;
import greymerk.roguelike.dungeon.Dungeon;
import greymerk.roguelike.dungeon.LevelGenerator;
import greymerk.roguelike.dungeon.base.DungeonFactory;
import greymerk.roguelike.dungeon.base.IDungeonFactory;
import greymerk.roguelike.dungeon.base.IDungeonRoom;
import greymerk.roguelike.dungeon.base.SecretFactory;
import greymerk.roguelike.dungeon.segment.ISegmentGenerator;
import greymerk.roguelike.dungeon.segment.SegmentGenerator;
import greymerk.roguelike.theme.ITheme;
import greymerk.roguelike.theme.Theme;
import greymerk.roguelike.util.Log;
import greymerk.roguelike.worldgen.Cardinal;
import greymerk.roguelike.worldgen.Coord;
import greymerk.roguelike.worldgen.IWorldEditor;
import greymerk.roguelike.worldgen.SpawnerSettings;

public class LevelSettings {

    /** A level needs at least a start node and one more node, otherwise the layout generator cannot terminate. */
    public static final int MIN_NUM_ROOMS = 2;
    public static final int MIN_RANGE = 8;
    public static final int MIN_SCATTER = 1;
    /**
     * Difficulty indexes the loot quality maps ({@code Quality}) and the enchant chance, both of which only define
     * levels 0..4. A settings file with a bigger {@code diff} used to reach {@code map.get(level)} and return null
     * (NPE in loot generation) or call {@code rand.nextInt(6 - level)} with a non-positive bound.
     */
    public static final int MAX_DIFFICULTY = 4;

    private int numRooms;
    private int range;
    private int scatter;
    private int levelDifficulty;

    // Tracks whether a value was actually specified by a setting/JSON file. Without this the merge below had to
    // guess by comparing the value against the global config, which made it impossible to explicitly set a value
    // equal to the config default (and read the config on every merge).
    private boolean numRoomsSet;
    private boolean rangeSet;
    private boolean scatterSet;

    private DungeonFactory rooms;
    private SecretFactory secrets;
    private ITheme theme;
    private SegmentGenerator segments;
    private SpawnerSettings spawners;
    private LevelGenerator generator;

    public LevelSettings() {
        numRooms = Math.max(MIN_NUM_ROOMS, RogueConfig.getInt(RogueConfig.LEVELMAXROOMS));
        range = Math.max(MIN_RANGE, RogueConfig.getInt(RogueConfig.LEVELRANGE));
        scatter = Math.max(MIN_SCATTER, RogueConfig.getInt(RogueConfig.LEVELSCATTER));
        levelDifficulty = -1;
    }

    public LevelSettings(LevelSettings toCopy) {
        this.numRooms = toCopy.numRooms;
        this.range = toCopy.range;
        this.scatter = toCopy.scatter;
        this.numRoomsSet = toCopy.numRoomsSet;
        this.rangeSet = toCopy.rangeSet;
        this.scatterSet = toCopy.scatterSet;
        this.levelDifficulty = toCopy.levelDifficulty;
        this.rooms = toCopy.rooms != null ? new DungeonFactory(toCopy.rooms) : null;
        this.secrets = toCopy.secrets != null ? new SecretFactory(toCopy.secrets) : null;
        this.theme = toCopy.theme != null ? toCopy.theme : null;
        this.segments = toCopy.segments != null ? new SegmentGenerator(toCopy.segments) : null;
        this.spawners = toCopy.spawners;
        this.generator = toCopy.generator;
    }

    public LevelSettings(LevelSettings base, LevelSettings override) {

        this.numRooms = override.numRoomsSet ? override.numRooms : base.numRooms;
        this.range = override.rangeSet ? override.range : base.range;
        this.scatter = override.scatterSet ? override.scatter : base.scatter;
        this.numRoomsSet = override.numRoomsSet || base.numRoomsSet;
        this.rangeSet = override.rangeSet || base.rangeSet;
        this.scatterSet = override.scatterSet || base.scatterSet;

        this.levelDifficulty = (base.levelDifficulty != override.levelDifficulty && override.levelDifficulty != -1)
                || base.levelDifficulty == -1 ? override.levelDifficulty : base.levelDifficulty;

        if (base.rooms != null || override.rooms != null) {
            this.rooms = override.rooms == null ? new DungeonFactory(base.rooms) : new DungeonFactory(override.rooms);
        }

        if (base.secrets != null || override.secrets != null) {
            this.secrets = override.secrets == null ? new SecretFactory(base.secrets)
                    : new SecretFactory(override.secrets);
        }

        this.theme = override.theme == null ? base.theme : override.theme;

        if (base.segments != null || override.segments != null) {
            this.segments = override.segments == null ? new SegmentGenerator(base.segments)
                    : new SegmentGenerator(override.segments);
        }

        this.spawners = override.spawners == null ? base.spawners : override.spawners;
        this.generator = override.generator == null ? base.generator : override.generator;
    }

    public LevelSettings(JsonObject data) {
        this.numRooms = data.has("numRooms") ? clampNumRooms(data.get("numRooms").getAsInt())
                : Math.max(MIN_NUM_ROOMS, RogueConfig.getInt(RogueConfig.LEVELMAXROOMS));
        this.range = data.has("range") ? clampRange(data.get("range").getAsInt())
                : Math.max(MIN_RANGE, RogueConfig.getInt(RogueConfig.LEVELRANGE));
        this.scatter = data.has("scatter") ? clampScatter(data.get("scatter").getAsInt())
                : Math.max(MIN_SCATTER, RogueConfig.getInt(RogueConfig.LEVELSCATTER));
        this.numRoomsSet = data.has("numRooms");
        this.rangeSet = data.has("range");
        this.scatterSet = data.has("scatter");
        this.levelDifficulty = data.has("diff") ? readDifficulty(data) : -1;
        this.rooms = data.has("rooms") ? new DungeonFactory(data.get("rooms").getAsJsonArray()) : null;
        this.secrets = data.has("secrets") ? new SecretFactory(data.get("secrets").getAsJsonArray()) : null;
        this.theme = data.has("theme") ? Theme.create(data.get("theme").getAsJsonObject()) : null;
        this.segments = data.has("segments") ? new SegmentGenerator(data.get("segments").getAsJsonObject()) : null;
        this.spawners = data.has("spawners") ? new SpawnerSettings(data.get("spawners").getAsJsonObject()) : null;
        this.generator = data.has("generator") ? readGenerator(data) : null;
    }

    public LevelGenerator getGenerator() {

        if (this.generator == null) {
            return LevelGenerator.CLASSIC;
        }

        return this.generator;
    }

    public void setGenerator(LevelGenerator type) {
        this.generator = type;
    }

    public int getScatter() {
        return this.scatter;
    }

    public void setScatter(int scatter) {
        this.scatter = clampScatter(scatter);
        this.scatterSet = true;
    }

    public int getNumRooms() {
        return numRooms;
    }

    public void setNumRooms(int num) {
        numRooms = clampNumRooms(num);
        numRoomsSet = true;
    }

    private static LevelGenerator readGenerator(JsonObject data) {
        String name = data.get("generator").getAsString();
        try {
            return LevelGenerator.valueOf(name);
        } catch (IllegalArgumentException e) {
            Log.LOGGER.error("Unknown level generator \"{}\" in settings, using CLASSIC instead", name);
            return LevelGenerator.CLASSIC;
        }
    }

    private static int readDifficulty(JsonObject data) {
        int difficulty = data.get("diff").getAsInt();
        if (difficulty < 0) return -1;
        if (difficulty > MAX_DIFFICULTY) {
            Log.LOGGER.warn("Level difficulty {} is out of range 0..{}, clamping it", difficulty, MAX_DIFFICULTY);
            return MAX_DIFFICULTY;
        }
        return difficulty;
    }

    public static int clampDifficulty(int difficulty) {
        if (difficulty < 0) return 0;
        return Math.min(difficulty, MAX_DIFFICULTY);
    }

    private static int clampNumRooms(int num) {
        return Math.max(MIN_NUM_ROOMS, num);
    }

    private static int clampRange(int value) {
        return Math.max(MIN_RANGE, value);
    }

    private static int clampScatter(int value) {
        return Math.max(MIN_SCATTER, value);
    }

    public int getDifficulty(Coord pos) {

        if (this.levelDifficulty == -1) {
            return Dungeon.getLevel(pos.getY());
        }

        return clampDifficulty(levelDifficulty);
    }

    public void setDifficulty(int num) {
        this.levelDifficulty = num;
    }

    public IDungeonFactory getRooms() {
        return rooms;
    }

    public void setRooms(DungeonFactory rooms) {
        this.rooms = rooms;
    }

    public SecretFactory getSecrets() {
        return secrets;
    }

    /**
     * Generates a secret room for this level, or returns null when the level has no secret settings.
     * <p>
     * A settings file that lists {@code "overrides": ["SECRETS"]} without providing a {@code secrets} block leaves this
     * level with no factory; segment parts used to call {@code getSecrets().genRoom(...)} and NPE in the middle of the
     * tunnel, which aborted the rest of the level.
     */
    public IDungeonRoom generateSecretRoom(IWorldEditor editor, Random rand, Cardinal dir, Coord pos) {
        SecretFactory factory = this.secrets;
        if (factory == null) return null;
        return factory.genRoom(editor, rand, this, dir, pos);
    }

    public void setSecrets(SecretFactory secrets) {
        this.secrets = secrets;
    }

    public ISegmentGenerator getSegments() {
        return segments;
    }

    public void setSegments(SegmentGenerator segments) {
        this.segments = segments;
    }

    public ITheme getTheme() {
        return theme;
    }

    public void setTheme(ITheme theme) {
        this.theme = theme;
    }

    public SpawnerSettings getSpawners() {
        return this.spawners;
    }

    public void setSpawners(SpawnerSettings spawners) {
        this.spawners = spawners;
    }

    public int getRange() {
        return this.range;
    }

    public void setRange(int range) {
        this.range = clampRange(range);
        this.rangeSet = true;
    }
}
