package greymerk.roguelike.config;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Provides configuration information from a file.
 */
public class ConfigFile extends ConfigurationProvider {

    private String filename;
    private ConfigurationParser parser;

    /**
     * Creates a configuration file by parsing a certain file.
     *
     * \param [in] filename The name of the file to read. \param [in] parser A ConfigurationParser which will be used to
     * parse the data in the given file.
     */
    public ConfigFile(String filename, ConfigurationParser parser) throws Exception {

        this.filename = filename;
        this.parser = parser;

        File file = new File(filename);

        // If the file could not be opened, we just keep an empty set of configurations.
        if (!file.exists() || !file.isFile()) return;

        // The reader used to be leaked on every reload (and on every game start).
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {

            // Loop until all settings have been extracted
            for (;;) {

                // Attempt to extract setting
                Configuration config = parser.Parse(reader);

                // If setting could not be extracted, the file is done, break
                if (config == null) break;

                // We extracted a setting, insert it into the hash map
                kvp.put(config.Key, config.Value);
            }
        }
    }

    /**
     * Writes configurations back to the file from which they were originally drawn, according to the strategy used to
     * parse them.
     */
    public void Write() throws Exception {

        ConfigFileWriter.Write(filename, this, parser);

    }

}
