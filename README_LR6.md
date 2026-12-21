# Лабораторная работа №6. Мониторинг музыкального сервиса

Вариант 11. Проект продолжает ЛР №5: Java 17, Maven, JUnit, Checkstyle, SLF4J/Logback, Git и Jenkins. Музыкальный сервис моделирует воспроизведение треков (аудиофайлы не проигрываются). Добавлены Micrometer, HTTP endpoint метрик, конфигурации Prometheus и Grafana. В архиве сохранена исходная история Git и origin; изменения ЛР6 еще не закоммичены, чтобы можно было показать их на защите.

## 1. Подготовка и запуск (Windows)

1. Распаковать архив в отдельную папку, например `D:\labs\music-lab-lr6` (не поверх старого проекта).
2. Открыть в IntelliJ IDEA папку с `pom.xml` как Maven-проект. Выбрать JDK 17 или новее. Дождаться загрузки Maven-зависимостей (нужен Интернет, если их нет в кэше).
3. В CMD из корня проекта выполнить:

```bat
java -version
mvn -version
mvn compile
mvn test
mvn checkstyle:check
mvn package -DskipTests
```

Ожидается BUILD SUCCESS. В существующих тестах 19 методов; добавлен 1 тест на метрики. Итого 20 тестов при штатном запуске.

4. Запустить `src/main/java/musicservice/Application.java` через зеленую стрелку рядом с main. Альтернатива: из CMD выполнить `run.cmd` (собирает проект и копирует runtime-зависимости; при первом запуске Maven может скачать dependency plugin). Обычный `java -jar` не подходит: JAR не содержит внешние библиотеки.
5. Не закрывать приложение. В консоли будет меню. При запуске создается плейлист с тремя треками, поэтому начальные счетчики 4/4/0/0/0. Команды вводятся по одной с Enter.
6. Открыть http://localhost:8081/metrics — пять счетчиков должны быть видны в текстовом виде.

## 2. Prometheus и Grafana через Docker Desktop (основной вариант)

Если Docker Desktop еще не установлен, установить его с официального сайта https://www.docker.com/products/docker-desktop/ и запустить (Linux containers). Если Windows попросит включить WSL 2, выполнить требования установщика и перезапустить ПК. Docker нужен только для Prometheus и Grafana, Java запускается отдельно как выше. Если Docker использовать нельзя, см. раздел 7.

В отдельном CMD, в корне проекта:

```bat
docker compose up -d
docker compose ps
```

Первая команда скачивает образы и запускает два сервиса, вторая проверяет состояние. Настройки уже лежат в `compose.yaml` и `monitoring/`. Grafana автоматически получит Data Source и Dashboard из файлов. Порты: Java 8081, Prometheus 9090, Grafana 3000.

- http://localhost:9090/targets — job `music-service`, Target UP. Прометеус опрашивает `host.docker.internal:8081/metrics` каждые 5 секунд. Если DOWN, проверить Java, endpoint и разрешение доступа из Docker через Windows Firewall для частной сети.
- http://localhost:9090/graph — в поле Expression по очереди ввести запросы из раздела 3, Execute. Вкладка Table показывает число, Graph — график.
- http://localhost:3000 — логин `admin`, пароль `admin` (только локальная учебная среда); при запросе смены пароля можно выбрать Skip либо установить свой пароль. Открыть Connections -> Data sources -> Prometheus; URL `http://prometheus:9090`. Нажать Save & test, если кнопка доступна; иначе проверить через Explore и любой запрос. Этот адрес доступен Grafana внутри Docker, а не браузеру напрямую.
- http://localhost:3000/d/music-service-lr6 — Dashboard Music Service Monitoring (или Dashboards -> Music Service -> Music Service Monitoring). Установить период Last 15 minutes и обновление 5s. На панели 5 числовых показателей и один график. Не использовать старые данные как доказательство новой операции.

## 3. Эксперимент для защиты

Сначала показать начальные значения и не закрывать Java. Вводить команды в консоли запущенного приложения, а не в CMD с Docker. Подождать 5–10 секунд после каждого этапа для scrape и обновления Grafana.

| PromQL | Сразу после запуска | После команд 1, 2, 1 | После команды 3 | После команды 4 (доп.) |
|---|---:|---:|---:|---:|
| `application_operations_total` | 4 | 7 | 8 | 9 |
| `application_operations_success_total` | 4 | 7 | 7 | 7 |
| `application_operations_error_total` | 0 | 0 | 1 | 2 |
| `music_track_playback_total` | 0 | 3 | 3 | 3 |
| `music_track_unavailable_total` | 0 | 0 | 1 | 1 |

Это расчетные ожидаемые значения при точной последовательности действий, а не результаты проведенного здесь запуска. Команды 1 и 2 моделируют успешное воспроизведение, 3 — недоступный трек, 4 — попытка добавить дубликат. 5 выводит плейлист и не учитывается как операция мониторинга; 0 завершает приложение. Общий счетчик учитывает создание плейлиста, добавление треков и попытки воспроизведения. Каждая учтенная операция относится к успешным либо ошибочным. При ошибке воспроизведения появляется WARN в консоли, одновременно растут счетчики ошибок и недоступных треков. При перезапуске приложения счетчики обнуляются и вновь выполняются четыре стартовые операции; история временных рядов Prometheus сохраняется отдельно.

## 4. Git и Jenkins

В новом каталоге уже находится `.git` с историей старого проекта и его origin. Сначала проверить `git remote -v`, `git branch --show-current`, `git status`. Не использовать force push. Если это не ваш удаленный репозиторий, сначала изменить origin на свой.

```bat
git add -A
git commit -m "Lab 6: add monitoring with Prometheus and Grafana"
git push origin main
```

Если Git не знает имя/email, настроить `git config user.name "Your Name"` и `git config user.email "your-email@example.com"` (подставить свои данные). Если сервер содержит более новые коммиты, сначала согласовать изменения (`git pull --rebase`, решив конфликты при необходимости). Не добавлять `target`, `.idea`, `.vscode`.

В Jenkins открыть Job из ЛР5 -> Configure. Тип Pipeline, Definition: Pipeline script from SCM, SCM: Git, URL того же репозитория, branch `*/main`, Script Path `Jenkinsfile`. Save -> Build Now. Проверить Console Output: SHA коммита, Checkout, Build, Static Analysis, Test, Package, Finished: SUCCESS. Pipeline сохраняет JUnit-отчет и JAR. Для работы Jenkins нужны доступные из его среды Java, Maven и Git. Новый Jenkinsfile не привязан к пути старого ПК и не использует принудительный offline. Если Jenkins на старом Windows ПК использует отдельный кэш Maven и не может скачать зависимости, см. примечание ниже.

Если Jenkins не видит `mvn`, указать установленный Maven в Manage Jenkins -> Tools и добавить в Jenkinsfile блок `tools { maven 'ИМЯ_НАСТРОЕННОГО_MAVEN' }` после `agent any` (имя должно совпадать с настройками Jenkins). Если отсутствуют зависимости, использовать доступ к Maven Central либо заполнить локальный Maven-кэш Jenkins. В исходном Jenkinsfile использовался `C:/ProgramData/Jenkins/.jenkins/.m2/repository`: при наличии именно этой папки и необходимости можно добавить `-Dmaven.repo.local=C:/ProgramData/Jenkins/.jenkins/.m2/repository` к каждой Maven-команде в Jenkinsfile. Не включать `-o`, пока все зависимости и плагины не скачаны. Jenkins работает под своей учетной записью, поэтому кэш обычного пользователя может быть недоступен.

## 5. Повторный цикл изменения кода (Part 12)

Для демонстрации полного цикла после первого успешного Pipeline:

1. Остановить Java командой 0. В `Application.java` перед `metrics.startServer();` добавить строку `service.playTrack(PLAYLIST_ID, track3, true);` — теперь приложение при запуске дополнительно воспроизводит третий трек.
2. Выполнить `mvn test`, затем `git add src/main/java/musicservice/Application.java`, `git commit -m "Demonstrate playback metric after code change"`, `git push origin main`.
3. В Jenkins нажать Build Now. Показать новый commit SHA и успешные стадии. Затем обновить Maven-проект и запустить новую версию Application (или `run.cmd`).
4. Сравнить начальные значения: Total Operations = 5, Successful Operations = 5, Errors = 0, Successful Track Playbacks = 1, Unavailable Track Attempts = 0. Счетчик воспроизведений вырос на единицу из-за новой строки кода. Повторить команды 1 и 3 и показать изменение чисел и графика.

## 6. Что открывать преподавателю

1. `pom.xml`: зависимости `micrometer-core` (API счетчиков) и `micrometer-registry-prometheus` (экспорт в формате Prometheus).
2. `MusicMetrics.java`: пять Counter, `register(registry)`, `increment()`, `registry.scrape()`, HTTP server `/metrics` на порту 8081. Micrometer преобразует имена с точками в имена с подчеркиваниями и суффиксом `_total`.
3. `PlaylistService.java`: `createPlaylist`, `addTrack`, `playTrack`; показать `recordTrackPlaySuccess()` и `recordTrackUnavailable()` — счетчики изменяются в бизнес-логике. `recordError()` используется и для других ошибочных сценариев.
4. `MusicMetricsTest.java`: проверка экспорта и точных значений счетчиков после успешных и ошибочных операций. Maven test/Checkstyle.
5. `Application.java`: интерактивное меню; запустить. Показать `/metrics` в браузере.
6. `monitoring/prometheus.yml`: адрес приложения, путь `/metrics`, интервал 5 секунд. Открыть Targets, показать UP, выполнить PromQL.
7. Grafana: Data Source Prometheus, Dashboard, пять stat-панелей и график. Провести эксперимент из раздела 3, сравнить числовые показатели и сообщения Logging.
8. Git: `git log -2 --oneline`, удаленный репозиторий, `Jenkinsfile` и Jenkins Console Output. Показать полный цикл из раздела 5.

Короткая теория: Monitoring — наблюдение за работающей системой по числовым метрикам; Logging — текстовые записи событий; Static Analysis — проверка исходного кода без выполнения приложения. Counter — накопительный счетчик. Scrape — периодический запрос Prometheus к endpoint; Target — источник метрик; UP означает успешный опрос, DOWN — неуспешный. Time Series — значения метрики с отметками времени. PromQL — язык запросов. Grafana визуализирует данные из Prometheus (Data Source). Dashboard — набор панелей, Panel — один показатель или график. Метрики доказывают работу интеграции, если меняются после реальных операций приложения.

## 7. Если Docker Desktop недоступен: нативный запуск Windows

Можно установить Prometheus и Grafana отдельно с официальных сайтов https://prometheus.io/download/ и https://grafana.com/grafana/download/. Java-приложение остается тем же.

1. Распаковать Windows-архив Prometheus. В CMD из его папки запустить (путь заменить на реальный):

```bat
prometheus.exe --config.file="D:\labs\music-lab-lr6\monitoring\prometheus-local.yml"
```

2. Открыть `http://localhost:9090/targets` и проверить UP. Запустить Grafana согласно ее установке (Windows service либо `bin\grafana-server.exe` из корня распакованной Grafana). Открыть `http://localhost:3000`.
3. В Grafana: Connections -> Data sources -> Add data source -> Prometheus; URL `http://localhost:9090`; Save & test. В адресной строке открытого Data Source скопировать UID после `/edit/` (обычно путь `/connections/datasources/edit/<UID>`). Сделать копию `monitoring/grafana/dashboards/music-service.json`, заменить все `music-prometheus` на этот UID. Dashboards -> New -> Import -> Upload dashboard JSON file -> выбрать измененную копию -> Import. Если адрес UI отличается, UID доступен через настройки источника данных. Готовые панели и PromQL останутся теми же.

Не запускайте Docker- и нативные экземпляры одновременно на одинаковых портах. Для остановки Docker-версии выполнить `docker compose down` (данные сохранятся). `docker compose down -v` удаляет накопленную историю и настройки Grafana, использовать только осознанно для чистого старта.

## Статус проверки

Содержимое XML, YAML, JSON и ссылки между конфигурациями проверены статически. Maven и Docker отсутствуют в среде подготовки архива, сетевой доступ к Maven Central недоступен, поэтому фактический запуск измененного проекта, JUnit, Prometheus, Grafana и Jenkins нужно выполнить на вашем ПК. Готовые конфигурации не являются доказательством уже успешного запуска. Длительность операции не добавлена, поскольку по методичке эта панель требуется только при наличии соответствующей метрики.
