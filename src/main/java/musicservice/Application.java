package musicservice;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Scanner;
import musicservice.config.ApplicationConfig;
import musicservice.metrics.MusicMetrics;
import musicservice.model.Playlist;
import musicservice.model.Track;
import musicservice.model.User;
import musicservice.repository.InMemoryPlaylistRepository;
import musicservice.repository.PlaylistRepository;
import musicservice.service.AccountSettingsService;
import musicservice.service.PlaylistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Application {
    private static final Logger log = LoggerFactory.getLogger(Application.class);
    private static final int PLAYLIST_ID = 1;

    public static void main(String[] args) {
        int result = run(args);
        if (result != 0) {
            System.exit(result);
        }
    }

    private static int run(String[] args) {
        String mode = args.length == 0 ? "" : args[0];
        if (args.length > 1 || !validMode(mode)) {
            log.error("Usage: --check-config | --demo | --demo-with-account | no arguments (interactive)");
            return 2;
        }

        ApplicationConfig config;
        try {
            Path path = ApplicationConfig.selectPath(System.getProperty("app.config"), System.getenv("APP_CONFIG"));
            config = ApplicationConfig.load(path);
            String expectedEnvironment = System.getProperty("app.expectedEnvironment");
            if (expectedEnvironment != null && !expectedEnvironment.equals(config.getEnvironment())) {
                throw new IllegalArgumentException("Selected environment does not match app.environment");
            }
            log.info("Configuration loaded: {} (environment={})", path, config.getEnvironment());
            log.info("demo.max.listening.minutes={}, playlist.max.tracks={}",
                    config.getMaxListeningMinutes(), config.getMaxPlaylistTracks());
        } catch (IllegalArgumentException e) {
            log.error("CONFIGURATION ERROR: {}", e.getMessage());
            return 2;
        }

        if ("--check-config".equals(mode)) {
            log.info("CONFIGURATION OK");
            return 0;
        }

        String token = System.getenv("MUSIC_ADMIN_TOKEN");
        boolean requireAccount = "--demo-with-account".equals(mode);
        if (requireAccount && (token == null || token.isBlank())) {
            log.error("MUSIC_ADMIN_TOKEN is required for the account operation");
            return 2;
        }

        PlaylistRepository repository = new InMemoryPlaylistRepository();
        try (MusicMetrics metrics = new MusicMetrics()) {
            PlaylistService service = new PlaylistService(repository, metrics, config);
            User user = new User(1, "Alina");
            Playlist playlist = service.createPlaylist(PLAYLIST_ID, "Favorite tracks", user);

            if ("--demo".equals(mode) || requireAccount) {
                demo(service, playlist, user, token);
            } else {
                interactive(service, playlist, user, metrics, config);
            }
            return 0;
        } catch (IOException | RuntimeException e) {
            log.error("Application failed: {}", e.getMessage());
            return 1;
        }
    }

    private static boolean validMode(String mode) {
        return mode.isEmpty() || "--check-config".equals(mode) || "--demo".equals(mode)
                || "--demo-with-account".equals(mode);
    }

    private static Track sampleTrack(int id) {
        return new Track(id, "Track " + id, "Artist " + id, 2);
    }

    private static void demo(PlaylistService service, Playlist playlist, User user, String token) {
        System.out.println("=== PLAYLIST LIMIT: 5 add attempts ===");
        for (int i = 1; i <= 5; i++) {
            Track track = sampleTrack(i);
            attempt("Add track " + i, () -> service.addTrack(PLAYLIST_ID, track));
        }
        System.out.println("Playlist size: " + playlist.getTracks().size());

        System.out.println("=== DEMO LISTENING LIMIT: 4 attempts, 2 minutes each ===");
        for (int i = 1; i <= 4; i++) {
            attempt("Listen attempt " + i, () -> service.playTrack(PLAYLIST_ID, sampleTrack(1), true));
        }
        System.out.println("Listening used: " + service.getListeningMinutes(user) + " minutes");

        System.out.println("=== PROTECTED ACCOUNT SETTING ===");
        AccountSettingsService account = new AccountSettingsService(token);
        try {
            account.changeNotifications(user, false, null);
            throw new IllegalStateException("Missing token unexpectedly accepted");
        } catch (SecurityException e) {
            System.out.println("Without token: DENIED; notifications=" + user.isEmailNotificationsEnabled());
        }
        if (token != null && !token.isBlank()) {
            account.changeNotifications(user, false, token);
            System.out.println("With credential: OK; notifications=" + user.isEmailNotificationsEnabled());
        } else {
            System.out.println("Credential not set: authorized account demo skipped");
        }
    }

    private static void attempt(String label, Runnable operation) {
        try {
            operation.run();
            System.out.println(label + ": OK");
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.warn("{}: REJECTED ({})", label, e.getMessage());
        }
    }

    private static void interactive(PlaylistService service, Playlist playlist, User user,
                                    MusicMetrics metrics, ApplicationConfig config) throws IOException {
        for (int i = 1; i <= Math.min(3, config.getMaxPlaylistTracks()); i++) {
            service.addTrack(PLAYLIST_ID, sampleTrack(i));
        }

        metrics.startServer();
        int nextTrackId = 4;
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while (true) {
                System.out.println("\n1 - Play track 1 (2 simulated minutes)");
                System.out.println("2 - Play track 2 (2 simulated minutes)");
                System.out.println("3 - Play unavailable track (error)");
                System.out.println("4 - Add duplicate track (error)");
                System.out.println("5 - Show playlist and demo listening time");
                System.out.println("6 - Add a new track");
                System.out.println("0 - Exit");
                System.out.print("Select an option: ");
                System.out.flush();

                if (!scanner.hasNextLine()) {
                    break;
                }
                String choice = scanner.nextLine().trim();
                if ("0".equals(choice)) {
                    break;
                }
                switch (choice) {
                    case "1" -> attempt("Play", () -> service.playTrack(PLAYLIST_ID, sampleTrack(1), true));
                    case "2" -> attempt("Play", () -> service.playTrack(PLAYLIST_ID, sampleTrack(2), true));
                    case "3" -> attempt("Play", () -> service.playTrack(PLAYLIST_ID, sampleTrack(999), false));
                    case "4" -> attempt("Add", () -> service.addTrack(PLAYLIST_ID, sampleTrack(1)));
                    case "5" -> {
                        System.out.println(playlist.getTracks());
                        System.out.println("Listening used: " + service.getListeningMinutes(user) + " minutes");
                    }
                    case "6" -> {
                        Track track = sampleTrack(nextTrackId++);
                        attempt("Add", () -> service.addTrack(PLAYLIST_ID, track));
                    }
                    default -> System.out.println("Unknown command");
                }
            }
        }
    }
}
