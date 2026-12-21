package musicservice.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Immutable settings, loaded once at application startup. */
public class ApplicationConfig {
    private final String environment;
    private final int maxListeningMinutes;
    private final int maxPlaylistTracks;

    public ApplicationConfig(String environment, int maxListeningMinutes, int maxPlaylistTracks) {
        if (!"dev".equals(environment) && !"test".equals(environment)) {
            throw new IllegalArgumentException("app.environment must be dev or test");
        }
        if (maxListeningMinutes <= 0) {
            throw new IllegalArgumentException("demo.max.listening.minutes must be greater than zero");
        }
        if (maxPlaylistTracks <= 0) {
            throw new IllegalArgumentException("playlist.max.tracks must be greater than zero");
        }
        this.environment = environment;
        this.maxListeningMinutes = maxListeningMinutes;
        this.maxPlaylistTracks = maxPlaylistTracks;
    }

    public static ApplicationConfig loadSelected() {
        return load(selectPath(System.getProperty("app.config"), System.getenv("APP_CONFIG")));
    }

    // JVM property takes precedence over the environment variable.
    public static Path selectPath(String systemProperty, String environmentVariable) {
        String selected = systemProperty != null ? systemProperty : environmentVariable;
        if (selected == null || selected.isBlank()) {
            throw new IllegalArgumentException("Configuration path is required: -Dapp.config or APP_CONFIG");
        }
        return Path.of(selected);
    }

    public static ApplicationConfig load(Path path) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new IllegalArgumentException("Cannot read configuration file: " + path, e);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid properties file: " + path, e);
        }

        return new ApplicationConfig(
                required(properties, "app.environment"),
                positiveInteger(properties, "demo.max.listening.minutes"),
                positiveInteger(properties, "playlist.max.tracks"));
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Required configuration parameter is missing: " + key);
        }
        return value.trim();
    }

    private static int positiveInteger(Properties properties, String key) {
        String value = required(properties, key);
        try {
            int number = Integer.parseInt(value);
            if (number <= 0) {
                throw new IllegalArgumentException(key + " must be greater than zero");
            }
            return number;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(key + " must be an integer");
        }
    }

    public String getEnvironment() {
        return environment;
    }

    public int getMaxListeningMinutes() {
        return maxListeningMinutes;
    }

    public int getMaxPlaylistTracks() {
        return maxPlaylistTracks;
    }
}
