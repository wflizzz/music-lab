package musicservice.service;

import java.nio.file.Path;
import musicservice.config.ApplicationConfig;
import musicservice.metrics.MusicMetrics;
import musicservice.model.Playlist;
import musicservice.model.Track;
import musicservice.model.User;
import musicservice.repository.InMemoryPlaylistRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConfiguredPlaylistServiceTest {
    @Test
    void devAndTestEnforceDifferentTrackLimits() {
        checkTrackLimit("dev", 2);
        checkTrackLimit("test", 4);
    }

    @Test
    void devAndTestEnforceDifferentListeningLimits() {
        checkListeningLimit("dev", 1, 2);
        checkListeningLimit("test", 3, 6);
    }

    @Test
    void sameUserSharesTimeAcrossPlaylistsButAnotherUserHasOwnLimit() {
        try (MusicMetrics metrics = new MusicMetrics()) {
            PlaylistService service = service("dev", metrics);
            User first = new User(1, "First");
            User second = new User(2, "Second");
            Track track = new Track(1, "Track", "Artist", 2);
            service.createPlaylist(1, "List one", first);
            service.createPlaylist(2, "List two", first);
            service.createPlaylist(3, "List three", second);
            service.addTrack(1, track);
            service.addTrack(2, track);
            service.addTrack(3, track);
            service.playTrack(1, track, true);
            assertThrows(IllegalStateException.class, () -> service.playTrack(2, track, true));
            service.playTrack(3, track, true);
            assertEquals(2, service.getListeningMinutes(first));
            assertEquals(2, service.getListeningMinutes(second));
        }
    }

    private PlaylistService service(String environment, MusicMetrics metrics) {
        ApplicationConfig config = ApplicationConfig.load(Path.of("config", environment + ".properties"));
        return new PlaylistService(new InMemoryPlaylistRepository(), metrics, config);
    }

    private void checkTrackLimit(String environment, int expectedLimit) {
        try (MusicMetrics metrics = new MusicMetrics()) {
            PlaylistService service = service(environment, metrics);
            Playlist playlist = service.createPlaylist(1, "List", new User(1, "Owner"));
            for (int i = 1; i <= expectedLimit; i++) {
                service.addTrack(1, new Track(i, "Track " + i, "Artist", 2));
            }
            assertThrows(IllegalStateException.class,
                    () -> service.addTrack(1, new Track(99, "Extra", "Artist", 2)));
            assertEquals(expectedLimit, playlist.getTracks().size());
        }
    }

    private void checkListeningLimit(String environment, int allowedPlays, int expectedMinutes) {
        try (MusicMetrics metrics = new MusicMetrics()) {
            PlaylistService service = service(environment, metrics);
            User user = new User(1, "Owner");
            Track track = new Track(1, "Track", "Artist", 2);
            service.createPlaylist(1, "List", user);
            service.addTrack(1, track);
            for (int i = 0; i < allowedPlays; i++) {
                service.playTrack(1, track, true);
            }
            assertThrows(IllegalStateException.class, () -> service.playTrack(1, track, true));
            assertEquals(expectedMinutes, service.getListeningMinutes(user));
        }
    }
}
