package greymerk.roguelike.util;

/**
 * Looks up enum values by the names used in settings files.
 * <p>
 * Settings are edited by hand, so a typo in a name must not take the whole file down: {@code Enum.valueOf} throws
 * {@link IllegalArgumentException}, which used to abort loading of every dungeon in the file (or the entire level).
 * These helpers log the bad name and return a fallback instead.
 */
public final class EnumLookup {

    private EnumLookup() {}

    /**
     * @param type     enum class to look in
     * @param name     name from the settings file
     * @param fallback value to use when the name is unknown
     * @param what     short description of the setting, used in the log message
     */
    public static <E extends Enum<E>> E get(Class<E> type, String name, E fallback, String what) {
        if (name == null) {
            Log.LOGGER.error("Missing {} name in settings, using {} instead", what, fallback);
            return fallback;
        }

        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            Log.LOGGER.error("Unknown {} \"{}\" in settings, using {} instead", what, name, fallback);
            return fallback;
        }
    }

    /**
     * Same as {@link #get(Class, String, Enum, String)} but for values that can be skipped instead of replaced.
     *
     * @return the enum value, or {@code null} when the name is unknown
     */
    public static <E extends Enum<E>> E getOrNull(Class<E> type, String name, String what) {
        if (name == null) return null;

        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            Log.LOGGER.error("Unknown {} \"{}\" in settings, skipping it", what, name);
            return null;
        }
    }
}
