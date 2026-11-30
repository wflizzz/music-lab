package musicservice;

import musicservice.model.Playlist;
import musicservice.model.Track;
import musicservice.model.User;
import musicservice.repository.InMemoryPlaylistRepository;
import musicservice.repository.PlaylistRepository;
import musicservice.service.PlaylistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Application {
    private static final Logger log = LoggerFactory.getLogger(Application.class);

    //т внедр зав
    public static void main(String[] args) {

        PlaylistRepository repository = new InMemoryPlaylistRepository();
        //созд сервис и передаем ему реп через к
        //!!!
        PlaylistService service = new PlaylistService(repository);

        User user = new User(1, "алина");
        Track track1 = new Track(1, "песня 1", "певец 1");
        Track track2 = new Track(2, "песня 2", "певец 2");
        Track track3 = new Track(3, "песня 3", "певец 3");

        service.createPlaylist(1, "любимые треки", user);

        // 1-й и 2-й треки: добавление идет через INFO, но срабатывает WARN (меньше 3 треков)
        service.addTrack(1, track1);
        service.addTrack(1, track2);

        // 3-й трек: необходимое количество достигнуто, WARN уже не появляется
        service.addTrack(1, track3);

        // Ошибочный сценарий: дубликат трека -> ERROR
        try {
            service.addTrack(1, track1);
        } catch (IllegalStateException e) {
            log.warn("Перехвачено исключение при повторном добавлении трека: {}", e.getMessage());
        }

        Playlist playlist = repository.findById(1);
        log.info("Итоговый список треков в плейлисте: {}", playlist.getTracks());
    }
}