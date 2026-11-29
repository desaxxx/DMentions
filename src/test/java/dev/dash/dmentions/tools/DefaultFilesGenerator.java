package dev.dash.dmentions.tools;

import dev.dash.dmentions.config.ConfigKeys;
import dev.dash.dmentions.config.LangConfigFactory;
import dev.yoshi.xconfig.XConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Writes config.yml and lang/en-US.yml from the XConfig keys, the same way the plugin does on a fresh install.
 * Run through {@code ./gradlew generateDefaultFiles}, which points it at src/main/resources.
 */
public final class DefaultFilesGenerator {

    // keep in sync with the version DMentions#onEnable builds config.yml with
    public static final int CONFIG_VERSION = 1;

    public static final String CONFIG_FILE = "config.yml";
    public static final String LANG_FILE = "lang/en-US.yml";

    private static final Logger SILENT = Logger.getLogger("DefaultFilesGenerator");

    static {
        SILENT.setLevel(Level.OFF);
    }

    private DefaultFilesGenerator() {
    }

    public static void generate(Path folder) throws IOException {
        Path config = folder.resolve(CONFIG_FILE);
        Path lang = folder.resolve(LANG_FILE);
        Files.deleteIfExists(config);
        Files.deleteIfExists(lang);
        Files.createDirectories(lang.getParent());

        XConfig.builder(config).keys(ConfigKeys.class).logger(SILENT).version(CONFIG_VERSION).build();
        LangConfigFactory.create(lang).logger(SILENT).build();
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            throw new IllegalArgumentException("usage: DefaultFilesGenerator <resources folder>");
        }
        Path folder = Path.of(args[0]);
        generate(folder);
        System.out.println("Generated " + folder.resolve(CONFIG_FILE) + " and " + folder.resolve(LANG_FILE));
    }
}
