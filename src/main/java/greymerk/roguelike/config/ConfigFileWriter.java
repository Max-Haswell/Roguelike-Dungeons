package greymerk.roguelike.config;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/**
 * Allows configurations to be written to config files.
 */
public class ConfigFileWriter {

    /**
     * Writes a particular set of configurations to a particular file according to a particular representation.
     *
     * \param [in] filename The name of the file to which configuration data shall be written. \param [in] config The
     * configurations which shall be written to the given file. \param [in] writer A ConfigurationParser which
     * implements the desired strategy for representing configuration data in the file.
     */
    public static void Write(String filename, ConfigurationProvider config, ConfigurationParser writer)
            throws Exception {

        // Open the file for writing (not appending) and let the OS truncate it; the previous
        // "append + truncate(0)" combination left a half written file behind when writing failed.
        try (BufferedWriter buffered = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(filename, false), StandardCharsets.UTF_8))) {

            // Write all configurations
            for (Configuration c : config) writer.Write(buffered, c);
        }

    }

}
