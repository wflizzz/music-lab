package musicservice.service;
//бизнес-логика
import musicservice.model.Playlist;
import musicservice.model.Track;
import musicservice.model.User;
import musicservice.repository.PlaylistRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PlaylistService {
    //строка для создания экз логгер
    private static final Logger log = LoggerFactory.getLogger(PlaylistService.class);
    private static final int MIN_RECOMMENDED_TRACKS = 3;

    //поле для хранения репозитория (для внедрения разных реализаций)
    private final PlaylistRepository repository;
    //к с внедрением зависимости - подм реп
//!!! сл св
    public PlaylistService(PlaylistRepository repository) {
        this.repository = repository;
    }

    public Playlist createPlaylist(int id, String name, User owner) {
        Playlist playlist = new Playlist(id, name, owner);
        repository.save(playlist);
        return playlist;
    }

//в несущ плейлист трек добавить нельзя

    public void addTrack(int playlistId, Track track) {
        Playlist playlist = repository.findById(playlistId);
        //не нашли - исключение
        if (playlist == null) {
            log.error("Ошибка добавления трека '{}': плейлист с id {} не найден", track, playlistId);
            throw new IllegalArgumentException("Плейлист с id " + playlistId + " не найден");
        }

        if (playlist.containsTrack(track)) {
            log.error("Ошибка добавления трека '{}': композиция уже есть в плейлисте id {}", track, playlistId);
            throw new IllegalStateException("Композиция '" + track + "' уже есть в плейлисте");
        }

        playlist.addTrack(track);
        repository.save(playlist);
        log.info("Трек '{}' успешно добавлен в плейлист id {} (текущее количество треков: {})",
                track, playlistId, playlist.getTracks().size());

        if (playlist.getTracks().size() < MIN_RECOMMENDED_TRACKS) {
            log.warn("В плейлисте id {} недостаточно треков: {} из {} необходимых",
                    playlistId, playlist.getTracks().size(), MIN_RECOMMENDED_TRACKS);
        }
    }
}