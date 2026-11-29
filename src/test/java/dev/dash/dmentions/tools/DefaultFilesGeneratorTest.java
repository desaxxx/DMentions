package dev.dash.dmentions.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultFilesGeneratorTest {

    // Gradle runs tests from the project folder
    private static final Path RESOURCES = Path.of("src/main/resources");

    @TempDir
    Path dir;

    @Test
    void committedDefaultFilesMatchTheKeys() throws IOException {
        DefaultFilesGenerator.generate(dir);

        assertSame(DefaultFilesGenerator.CONFIG_FILE);
        assertSame(DefaultFilesGenerator.LANG_FILE);
    }

    private void assertSame(String file) throws IOException {
        Path committed = RESOURCES.resolve(file);
        assertTrue(Files.exists(committed), committed + " is missing, run ./gradlew generateDefaultFiles");
        assertEquals(read(dir.resolve(file)), read(committed),
                committed + " is out of date, run ./gradlew generateDefaultFiles");
    }

    // git may check the file out with CRLF on Windows, and the YAML writer indents blank lines inside a section
    // ("  "), which editors strip on save
    private static String read(Path path) throws IOException {
        return Files.readString(path).replace("\r\n", "\n").replaceAll("(?m)[ \\t]+$", "");
    }
}
