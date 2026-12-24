package greymerk.roguelike.util;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Central logger for the mod. Using log4j (shipped with Minecraft 1.7.10) instead of System.err/printStackTrace so
 * that messages end up in latest.log with a proper level and are filterable by pack authors.
 */
public final class Log {

    public static final Logger LOGGER = LogManager.getLogger("Roguelike");

    private Log() {}
}
