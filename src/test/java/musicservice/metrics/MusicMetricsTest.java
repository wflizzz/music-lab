package musicservice.metrics;

import musicservice.config.ApplicationConfig;
import musicservice.model.Track;
import musicservice.model.User;
import musicservice.repository.InMemoryPlaylistRepository;
import musicservice.service.PlaylistService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MusicMetricsTest {
    @Test
    void successfulAndFailedOperationsChangeMetrics() {
        try (MusicMetrics metrics = new MusicMetrics()) {
            PlaylistService service = new PlaylistService(
                    new InMemoryPlaylistRepository(), metrics, new ApplicationConfig("test", 6, 4));
            Track available = new Track(1, "Track", "Artist");
            Track unavailable = new Track(2, "Unavailable", "Artist");
            assertMetric(metrics, "application_operations_total", 0);
            service.createPlaylist(1, "Favorites", new User(1, "User"));
            service.addTrack(1, available);
            service.playTrack(1, available, true);
            assertThrows(IllegalStateException.class, () -> service.playTrack(1, unavailable, false));
            assertThrows(IllegalStateException.class, () -> service.addTrack(1, available));
            assertMetric(metrics, "application_operations_total", 5);
            assertMetric(metrics, "application_operations_success_total", 3);
            assertMetric(metrics, "application_operations_error_total", 2);
            assertMetric(metrics, "music_track_playback_total", 1);
            assertMetric(metrics, "music_track_unavailable_total", 1);
        }
    }

    private void assertMetric(MusicMetrics metrics, String name, double expected) {
        String line = metrics.scrape().lines().filter(value -> value.startsWith(name + " "))
                .findFirst().orElseThrow();
        assertEquals(expected, Double.parseDouble(line.substring(name.length()).trim()));
    }
}
