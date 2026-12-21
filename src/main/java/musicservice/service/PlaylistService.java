package musicservice.service;

import java.util.HashMap;
import java.util.Map;
import musicservice.config.ApplicationConfig;
import musicservice.metrics.MusicMetrics;
import musicservice.model.Playlist;
import musicservice.model.Track;
import musicservice.model.User;
import musicservice.repository.PlaylistRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PlaylistService {
    private static final Logger log = LoggerFactory.getLogger(PlaylistService.class);
    private static final int MIN_RECOMMENDED_TRACKS = 3;

    private final PlaylistRepository repository;
    private final MusicMetrics metrics;
    private final ApplicationConfig config;
    private final Map<Integer, Integer> listeningMinutes = new HashMap<>();

    public PlaylistService(PlaylistRepository repository, MusicMetrics metrics, ApplicationConfig config) {
        this.repository = repository;
        this.metrics = metrics;
        this.config = config;
    }

    public int getListeningMinutes(User user) {
        return listeningMinutes.getOrDefault(user.getId(), 0);
    }

    public MusicMetrics getMetrics() {
        return metrics;
    }

    public Playlist createPlaylist(int id, String name, User owner) {
        Playlist playlist = new Playlist(id, name, owner);
        repository.save(playlist);
        metrics.recordSuccess();
        log.info("Created playlist id {} with name '{}'", id, name);
        return playlist;
    }

    public void addTrack(int playlistId, Track track) {
        Playlist playlist = repository.findById(playlistId);

        if (playlist == null) {
            metrics.recordError();
            log.error("Cannot add track '{}': playlist id {} not found",
                    track, playlistId);
            throw new IllegalArgumentException("Playlist id " + playlistId + " not found");
        }

        if (playlist.containsTrack(track)) {
            metrics.recordError();
            log.error("Cannot add track '{}': track already exists in playlist id {}",
                    track, playlistId);
            throw new IllegalStateException("Track '" + track + "' already exists");
        }

        if (playlist.getTracks().size() >= config.getMaxPlaylistTracks()) {
            metrics.recordError();
            throw new IllegalStateException("Playlist track limit reached: " + config.getMaxPlaylistTracks());
        }

        playlist.addTrack(track);
        repository.save(playlist);
        metrics.recordSuccess();

        log.info("Track '{}' added to playlist id {} (total tracks: {})",
                track, playlistId, playlist.getTracks().size());

        if (playlist.getTracks().size() < MIN_RECOMMENDED_TRACKS) {
            log.warn("Playlist id {} has too few tracks: {} of {} recommended",
                    playlistId, playlist.getTracks().size(), MIN_RECOMMENDED_TRACKS);
        }
    }

    public void playTrack(int playlistId, Track track, boolean available) {
        Playlist playlist = repository.findById(playlistId);

        if (playlist == null) {
            metrics.recordError();
            log.error("Cannot play track '{}': playlist id {} not found",
                    track, playlistId);
            throw new IllegalArgumentException("Playlist id " + playlistId + " not found");
        }

        if (!available || !playlist.containsTrack(track)) {
            metrics.recordTrackUnavailable();
            log.warn("Attempt to play unavailable track '{}' in playlist id {}",
                    track, playlistId);
            throw new IllegalStateException("Track '" + track + "' is unavailable");
        }

        Track storedTrack = playlist.getTracks().stream().filter(track::equals).findFirst().orElseThrow();
        User owner = playlist.getOwner();
        int used = getListeningMinutes(owner);
        int limit = config.getMaxListeningMinutes();
        if (storedTrack.getDurationMinutes() > limit - used) {
            metrics.recordError();
            throw new IllegalStateException("Demo listening limit exceeded: " + used + "/" + limit + " minutes");
        }

        listeningMinutes.put(owner.getId(), used + storedTrack.getDurationMinutes());
        metrics.recordTrackPlaySuccess();
        log.info("Playing track '{}' from playlist id {} (demo minutes: {}/{})",
                storedTrack, playlistId, getListeningMinutes(owner), limit);
    }
}