package musicservice;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import musicservice.metrics.MusicMetrics;
import musicservice.model.Track;
import musicservice.model.User;
import musicservice.repository.InMemoryPlaylistRepository;
import musicservice.repository.PlaylistRepository;
import musicservice.service.PlaylistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Application {
    private static final Logger log = LoggerFactory.getLogger(Application.class);
    private static final int PLAYLIST_ID = 1;

    public static void main(String[] args) throws IOException {
        PlaylistRepository repository = new InMemoryPlaylistRepository();

        try (MusicMetrics metrics = new MusicMetrics();
             Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {

            PlaylistService service = new PlaylistService(repository, metrics);

            User user = new User(1, "Alina");
            Track track1 = new Track(1, "Track 1", "Artist 1");
            Track track2 = new Track(2, "Track 2", "Artist 2");
            Track track3 = new Track(3, "Track 3", "Artist 3");
            Track unavailableTrack = new Track(4, "Unavailable track", "Artist 4");

            service.createPlaylist(PLAYLIST_ID, "Favorite tracks", user);
            service.addTrack(PLAYLIST_ID, track1);
            service.addTrack(PLAYLIST_ID, track2);
            service.addTrack(PLAYLIST_ID, track3);

            metrics.startServer();

            while (true) {
                System.out.println("\n1 - Play track 1");
                System.out.println("2 - Play track 2");
                System.out.println("3 - Play unavailable track (error)");
                System.out.println("4 - Add duplicate track (error)");
                System.out.println("5 - Show playlist");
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

                try {
                    switch (choice) {
                        case "1" -> service.playTrack(PLAYLIST_ID, track1, true);
                        case "2" -> service.playTrack(PLAYLIST_ID, track2, true);
                        case "3" -> service.playTrack(PLAYLIST_ID, unavailableTrack, false);
                        case "4" -> service.addTrack(PLAYLIST_ID, track1);
                        case "5" -> System.out.println(repository.findById(PLAYLIST_ID).getTracks());
                        default -> System.out.println("Unknown command");
                    }
                } catch (IllegalArgumentException | IllegalStateException e) {
                    log.warn("Operation failed: {}", e.getMessage());
                }
            }
        }
    }
}