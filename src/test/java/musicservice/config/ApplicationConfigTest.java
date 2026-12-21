package musicservice.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationConfigTest {
    @TempDir
    Path tempDir;

    @Test
    void loadsBothExternalFiles() {
        ApplicationConfig dev = ApplicationConfig.load(Path.of("config/dev.properties"));
        ApplicationConfig test = ApplicationConfig.load(Path.of("config/test.properties"));
        assertEquals("dev", dev.getEnvironment());
        assertEquals(3, dev.getMaxListeningMinutes());
        assertEquals(2, dev.getMaxPlaylistTracks());
        assertEquals("test", test.getEnvironment());
        assertEquals(6, test.getMaxListeningMinutes());
        assertEquals(4, test.getMaxPlaylistTracks());
    }

    @Test
    void selectsSystemPropertyFirstAndEnvironmentAsFallback() {
        assertEquals(Path.of("first.properties"), ApplicationConfig.selectPath("first.properties", "other.properties"));
        assertEquals(Path.of("other.properties"), ApplicationConfig.selectPath(null, "other.properties"));
        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.selectPath(null, null));
        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.selectPath(" ", "other.properties"));
    }

    @Test
    void rejectsMissingFile() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ApplicationConfig.load(tempDir.resolve("missing.properties")));
        assertTrue(error.getMessage().contains("Cannot read configuration file"));
    }

    @Test
    void rejectsMissingAndBlankParameters() throws IOException {
        assertInvalid("app.environment=dev\ndemo.max.listening.minutes=3\n", "playlist.max.tracks");
        assertInvalid(properties("dev", " ", "2"), "demo.max.listening.minutes");
        assertInvalid(properties("", "3", "2"), "app.environment");
    }

    @Test
    void rejectsInvalidTypesAndRanges() throws IOException {
        assertInvalid(properties("dev", "abc", "2"), "must be an integer");
        assertInvalid(properties("dev", "3", "abc"), "must be an integer");
        assertInvalid(properties("dev", "0", "2"), "greater than zero");
        assertInvalid(properties("dev", "-1", "2"), "greater than zero");
        assertInvalid(properties("dev", "3", "0"), "greater than zero");
        assertInvalid(properties("dev", "3", "-2"), "greater than zero");
        assertInvalid(properties("dev", "2147483648", "2"), "must be an integer");
    }

    @Test
    void rejectsUnsupportedEnvironment() throws IOException {
        assertInvalid(properties("prod", "3", "2"), "app.environment must be dev or test");
    }

    private String properties(String env, String minutes, String tracks) {
        return "app.environment=" + env + "\ndemo.max.listening.minutes=" + minutes
                + "\nplaylist.max.tracks=" + tracks;
    }

    private void assertInvalid(String content, String expectedMessage) throws IOException {
        Path path = tempDir.resolve("config.properties");
        Files.writeString(path, content);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ApplicationConfig.load(path));
        assertTrue(error.getMessage().contains(expectedMessage), error.getMessage());
    }
}
