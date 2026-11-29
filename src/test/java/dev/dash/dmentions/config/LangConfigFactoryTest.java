package dev.dash.dmentions.config;

import dev.dash.dmentions.message.Channel;
import dev.dash.dmentions.message.Notification;
import dev.yoshi.xconfig.XConfig;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LangConfigFactoryTest {

    private static final Logger SILENT = Logger.getLogger("LangConfigFactoryTest");

    static {
        SILENT.setLevel(Level.OFF);
    }

    @TempDir
    Path dir;

    private static List<Path> bundledLanguages() throws IOException, URISyntaxException {
        URL folder = LangConfigFactoryTest.class.getClassLoader().getResource("lang");
        assertNotNull(folder, "the jar ships a lang folder");
        try (Stream<Path> files = Files.list(Path.of(folder.toURI()))) {
            return files.filter(path -> path.getFileName().toString().endsWith(".yml")).sorted().toList();
        }
    }

    private List<Path> filesIn(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.toList();
        }
    }

    // a shipped file with an older (or no) config-version would be "migrated" and backed up on every fresh install
    @Test
    void shippedLanguagesOpenWithoutAMigration() throws Exception {
        List<Path> bundled = bundledLanguages();
        assertFalse(bundled.isEmpty());

        for (Path source : bundled) {
            Path folder = Files.createDirectories(dir.resolve(source.getFileName().toString() + "-dir"));
            Path copy = Files.copy(source, folder.resolve(source.getFileName()));

            LangConfigFactory.create(copy).logger(SILENT).build();

            assertTrue(Files.readString(copy).contains("config-version: " + LangConfigFactory.VERSION),
                    source.getFileName() + " must carry config-version " + LangConfigFactory.VERSION);
            assertTrue(filesIn(folder).equals(List.of(copy)),
                    source.getFileName() + " left a migration backup: " + filesIn(folder));
        }
    }

    @Test
    void aGeneratedLanguageOpensWithoutAMigrationAfterwards() throws IOException {
        Path file = dir.resolve("es-ES.yml");

        LangConfigFactory.create(file).logger(SILENT).build();
        LangConfigFactory.create(file).logger(SILENT).build();

        assertTrue(Files.readString(file).contains("config-version: " + LangConfigFactory.VERSION));
        assertTrue(filesIn(dir).equals(List.of(file)), "no backup expected: " + filesIn(dir));
    }

    // a language file as 2.0.0 left it, edited by the server owner
    private static final String VERSION_1_FILE = """
            config-version: 1
            cooldown_warn:
              - "ACTION_BAR=<red>Biraz bekle: <remaining>"
            update_available:
              - "CHAT=<prefix> <yellow>Yeni sürüm: <white><latest>"
            player:
              sender_message: []
              target_message:
                - "CHAT=<sender> senden bahsetti."
            """;

    @Test
    void version1FileLosesTheUpdateMessageAndKeepsTheOwnersMessages() throws IOException {
        Path file = Files.writeString(dir.resolve("tr-TR.yml"), VERSION_1_FILE);

        XConfig lang = LangConfigFactory.create(file).logger(SILENT).build();

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
        assertFalse(yaml.contains("update_available"), "update_available is still in the file");
        assertEquals(LangConfigFactory.VERSION, yaml.getInt("config-version"));

        assertEquals(List.of(new Notification(Channel.ACTION_BAR, "<red>Biraz bekle: <remaining>", "")),
                lang.get(LangKeys.COOLDOWN_WARN));
        assertEquals(List.of(), lang.get(LangKeys.PLAYER_SENDER_MESSAGE), "an emptied message stays disabled");
        assertEquals(List.of(new Notification(Channel.CHAT, "<sender> senden bahsetti.", "")),
                lang.get(LangKeys.PLAYER_TARGET_MESSAGE));
        assertTrue(yaml.contains("command.reload.failed"), "missing keys are completed");
    }

    @Test
    void version1FileIsBackedUpOnceWithItsOriginalContent() throws IOException {
        Path file = Files.writeString(dir.resolve("tr-TR.yml"), VERSION_1_FILE);

        LangConfigFactory.create(file).logger(SILENT).build();
        LangConfigFactory.create(file).logger(SILENT).build();

        List<Path> backups = filesIn(dir).stream().filter(path -> !path.equals(file)).toList();
        assertEquals(1, backups.size(), "one backup expected: " + filesIn(dir));
        assertEquals(VERSION_1_FILE, Files.readString(backups.getFirst()));
    }
}
