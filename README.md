# Лабораторная работа №7 — вариант 11 (музыкальный сервис)

Управление конфигурацией Java-приложения и разделение окружений.
Проект основан на ЛР №6. Сохранены Maven, Git, Checkstyle, JUnit, SLF4J/Logback,
Micrometer, Prometheus и Grafana. Подробности мониторинга — в README_LR6.md.

## 1. Параметры варианта

| Параметр | dev | test |
|---|---:|---:|
| app.environment | dev | test |
| demo.max.listening.minutes | 3 | 6 |
| playlist.max.tracks | 2 | 4 |

Оба файла расположены в config/ вне JAR. Все три параметра обязательны.
Название окружения — строго dev или test, лимиты — положительные целые числа (int).
Если обязательное значение отсутствует, равно нулю, отрицательное, не является числом
или указано неизвестное окружение, приложение сообщает о CONFIGURATION ERROR и
завершается с кодом 2 до бизнес-операций. Отсутствие файла также является ошибкой.
Путь передается через -Dapp.config либо APP_CONFIG (системное свойство приоритетнее;
явно переданный пустой путь считается ошибкой).

Время прослушивания в учебном сценарии моделируется, а не измеряется секундомером.
У каждого демонстрационного трека длительность 2 минуты; сервис суммирует успешные
прослушивания по идентификатору пользователя в рамках одного запуска приложения.
Трек целиком отклоняется, если его длительность превышает остаток лимита.
Неуспешная операция не меняет ни размер плейлиста, ни прослушанное время.

## 2. Запуск на Windows (CMD, не PowerShell)

Распакуйте архив полностью, включая скрытый каталог .git. Откройте папку проекта
music-lab-lr7 в IntelliJ IDEA как Maven-проект. В терминале CMD из этой папки:

```bat
java -version
mvn -version
mvn clean package dependency:copy-dependencies -DincludeScope=runtime
```

Нужен JDK 17 или новее и Maven. Checkstyle и JUnit запускаются при package.
Получатся target/music-lab-1.0-SNAPSHOT.jar и библиотеки в target/dependency/.
JAR содержит Main-Class и Class-Path, поэтому запускать его надо рядом с dependency/.

### Два окружения — без повторной сборки

```bat
certutil -hashfile target\music-lab-1.0-SNAPSHOT.jar SHA256
java -Dapp.config=config/dev.properties -jar target/music-lab-1.0-SNAPSHOT.jar --demo
java -Dapp.config=config/test.properties -jar target/music-lab-1.0-SNAPSHOT.jar --demo
certutil -hashfile target\music-lab-1.0-SNAPSHOT.jar SHA256
```

В обоих сценариях программа пытается добавить 5 разных треков и 4 раза
прослушать первый трек (2 минуты за попытку).

| Результат | dev | test |
|---|---:|---:|
| Добавлено треков | 2 | 4 |
| Отклонено добавлений | 3 | 1 |
| Успешных прослушиваний | 1 | 3 |
| Отклонено прослушиваний | 3 | 1 |
| Listening used | 2 min | 6 min |

Лимит dev равен 3 минутам, но второе двухминутное прослушивание превысило бы его.
Ожидаемые отказы бизнес-операций — не ошибка сборки, это успешная демонстрация лимита.

В режиме --demo без MUSIC_ADMIN_TOKEN программа показывает отказ в изменении аккаунта
и пропускает разрешенную операцию. Для локальной проверки можно ввести произвольный
**фиктивный** токен в переменную среды вручную:

```bat
set /p MUSIC_ADMIN_TOKEN=Enter a fake test token:
java -Dapp.config=config/dev.properties -jar target/music-lab-1.0-SNAPSHOT.jar --demo-with-account
set "MUSIC_ADMIN_TOKEN="
```

Ожидается: Without token: DENIED; notifications=true,
затем With credential: OK; notifications=false. Содержимое токена не логируется.
Настоящие пароли/токены не использовать. В Jenkins будет использован Credentials.

### Проверка конфигурации без выполнения операций

```bat
java -Dapp.config=config/dev.properties -jar target/music-lab-1.0-SNAPSHOT.jar --check-config
java -Dapp.config=config/examples/invalid.properties -jar target/music-lab-1.0-SNAPSHOT.jar --check-config
echo %ERRORLEVEL%
```

Первая команда: CONFIGURATION OK.
Вторая: CONFIGURATION ERROR: demo.max.listening.minutes must be greater than zero.
Код завершения второй команды: 2.

Проверка переменной окружения (без -Dapp.config):

```bat
set "APP_CONFIG=config/test.properties"
java -jar target/music-lab-1.0-SNAPSHOT.jar --check-config
set "APP_CONFIG="
```

### Итоговый эксперимент без пересборки JAR

```bat
copy config\dev.properties config\experiment.local.properties
notepad config\experiment.local.properties
```

Измените только playlist.max.tracks=2 на playlist.max.tracks=3, сохраните файл.
(Файл experiment.local.properties игнорируется Git.)

```bat
java -Dapp.config=config/experiment.local.properties -jar target/music-lab-1.0-SNAPSHOT.jar --demo
certutil -hashfile target\music-lab-1.0-SNAPSHOT.jar SHA256
del config\experiment.local.properties
```

Ожидается Playlist size: 3 и та же SHA256, что и при первом запуске. Это доказывает,
что конфигурация внешняя и изменение не требует компиляции.

### Интерактивный режим и метрики ЛР №6

```bat
java -Dapp.config=config/test.properties -jar target/music-lab-1.0-SNAPSHOT.jar
```

Открывается меню. 1/2 — прослушивание, 3 — недоступный трек, 4 — дубликат,
5 — плейлист/время, 6 — добавить новый трек, 0 — выход.
Метрики доступны на http://localhost:8081/metrics до выхода.
Prometheus/Grafana запускаются как в ЛР №6. Для автоматической демонстрации
HTTP-сервер не запускается, поэтому Jenkins не зависает и не занимает порт.

Альтернативный запуск с пересборкой: run.cmd dev --demo
или run.cmd test (интерактивный режим).

## 3. Git и Jenkins (сохраняем предыдущую Job)

В архиве оставлена исходная история Git из ЛР №6 и remote origin. Изменения ЛР №7
не закоммичены, чтобы вы сделали собственный commit после проверки. В CMD:

```bat
git status
git remote -v
git add -A
git diff --cached --stat
git commit -m "Lab 7: configuration management, variant 11"
git push origin main
```

Если Git просит настроить имя/email — укажите собственные. Если удаленная ветка
ушла вперед после создания предоставленного архива, не используйте force push:
сначала проверьте историю git fetch / git log и согласуйте изменения.
Remote в архиве: https://github.com/wflizzz/music-lab.git.

### Credentials — сделать до запуска Jenkins

1. Откройте Jenkins: http://localhost:8080.
2. Manage Jenkins → Credentials → System → Global credentials (unrestricted).
3. Add Credentials. Kind: Secret text; Scope: Global.
4. Secret: придумайте любое фиктивное тестовое значение (не пароль от ваших сервисов).
5. ID: music-admin-token (точно так, как в Jenkinsfile).
6. Description: Lab 7 demo token. Create.

В Jenkinsfile withCredentials привязывает секрет к MUSIC_ADMIN_TOKEN только
на этапе Application Demo. Java берет его через System.getenv. Учебная операция
changeNotifications проверяет предоставленный ключ и изменяет email-уведомления
пользователя. Сначала демонстрируется отказ без ключа, затем успешное изменение.
Токен не передается аргументом командной строки, не печатается, не находится в
.properties и не добавляется в Git. Это учебная модель проверки доступа,
а не полноценная система аутентификации.

### Pipeline

Если существующая music-lab-pipeline настроена как Pipeline script from SCM,
оставьте Git URL, ветку main и Script Path: Jenkinsfile. Если Job отсутствует:
New Item → Pipeline → Pipeline script from SCM → Git, Repository URL —
ваш origin, Branch Specifier */main, Script Path Jenkinsfile → Save.

После push запустите Build Now (при первом применении нового Jenkinsfile нужный
параметр может появиться только после первого запуска). Затем Build with Parameters:
APP_ENV = dev → Build. Повторите с APP_ENV = test.

Этапы: Checkout → Build → Static Analysis → Test → Package →
Configuration Check → Application Demo. На Configuration Check происходит
загрузка выбранного файла и проверка соответствия app.environment выбору Jenkins.
Если конфигурация неверна — java возвращает 2, bat помечает stage как failed,
Application Demo не выполняется. Application Demo использует ту же конфигурацию
и Credential. Успешный сценарий завершается автоматически.

Сохранена настройка прежнего Windows-агента: MAVEN_OPTS указывает на
C:/ProgramData/Jenkins/maven-repository, Maven запускается в offline-режиме.
Если Jenkins сообщает, что dependency:copy-dependencies plugin/dependency отсутствует
в локальном кэше, заранее загрузите его в этот репозиторий в CMD с доступом к Maven Central
(при необходимости с правами записи в каталог Jenkins):

```bat
set "MAVEN_OPTS=-Dmaven.repo.local=C:/ProgramData/Jenkins/maven-repository"
mvn clean package dependency:copy-dependencies -DincludeScope=runtime
set "MAVEN_OPTS="
```

Либо с разрешения преподавателя уберите -o в Jenkinsfile при доступе к интернету.
Если Jenkins сообщает об отсутствии credentials — проверьте ID music-admin-token
и доступность Credential для текущей Job (Secret text, Global).

## 4. Что открывать и говорить на защите

1. config/dev.properties и config/test.properties — показать два различных лимита.
2. ApplicationConfig.java — selectPath, Properties.load, required, positiveInteger.
   «Настройки читаются один раз при старте. Невалидная конфигурация завершает запуск».
3. PlaylistService.java — addTrack проверяет playlist.max.tracks; playTrack проверяет
   накопленное время пользователя перед воспроизведением. Объект ApplicationConfig
   передается в конструктор, а не создается внутри бизнес-метода.
4. Запустить пару команд из раздела 2. Показать 2 vs 4 трека, 2 vs 6 минут,
   отклоненные операции и одинаковый SHA256 JAR. Показать эксперимент с локальной копией.
5. Негативная конфигурация — invalid.properties, нулевой лимит, exit code 2.
6. JUnit: ApplicationConfigTest (загрузка, приоритет, отсутствие файла, значения,
   окружение), ConfiguredPlaylistServiceTest (разные лимиты, учет по пользователю),
   AccountSettingsServiceTest (запрет без секрета и успех с правильным ключом).
   Прежние тесты сохранены и используют явно переданную тестовую конфигурацию.
7. AccountSettingsService.java и .gitignore — секрет нигде не сохраняется.
   Показать только ID Credential в Jenkins (не раскрывать поле Secret).
8. Jenkinsfile: choice APP_ENV, Configuration Check, withCredentials и bat.
   Jenkins — две сборки, Console Output; выбранное окружение, CONFIGURATION OK,
   разные результаты демонстрации и With credential: OK; notifications=false.
   Успешный результат — зеленые стадии и BUILD SUCCESS.
9. Git: git log -2 --oneline, git status, последний commit на GitHub.

Краткая формулировка:
«В ЛР №7 я вынесла настройки музыкального сервиса из кода во внешние .properties.
В dev и test отличаются лимит плейлиста и лимит времени демопрослушивания.
Модуль конфигурации проверяет обязательные значения до бизнес-операций.
Один JAR работает с разными файлами. Jenkins выбирает окружение через APP_ENV,
проверяет конфигурацию, затем запускает демонстрацию. Тестовый ключ приходит
из Jenkins Credentials и используется при изменении настройки аккаунта,
не записываясь в Git или лог».

## 5. Контрольные вопросы (коротко)

- Configuration Management — управление настройками, их хранением, проверкой и применением.
- Environment — окружение запуска (dev — разработка, test — проверка).
- .properties — текстовые пары ключ=значение; java.util.Properties читает этот формат.
- Внешний файл конфигурации изменяется без пересборки JAR; ресурс внутри JAR — часть сборки.
- Environment Variables — переменные процесса ОС; Java читает их System.getenv.
- Default Value — значение по умолчанию для необязательного параметра. Обязательные
  параметры нельзя молча подменять при ошибке.
- Configuration Validation — проверка наличия, типа, диапазона и допустимых значений.
- Secrets — конфиденциальные данные. Jenkins Credentials позволяет хранить и передавать
  их этапам Pipeline; нельзя выводить значение в логи.
- .gitignore предотвращает случайное добавление новых файлов, но не удаляет уже
  отслеживаемые файлы или предыдущие записи из истории Git.
- Logging позволяет определить окружение, успешную загрузку и причину отказа.
- --check-config только проверяет конфигурацию; --demo выполняет бизнес-операции.

## 6. Статус проверки

Исходные Java-классы скомпилированы с настройкой языка Java 17; при локальной
проверке с временными заменами библиотечных API выполнена логика 31 тестового
метода, оба сценария dev/test и ошибочные конфигурации. Это не заменяет
проверку с настоящими зависимостями Maven; временные замены в архив не включены.
В среде подготовки отсутствуют Maven, Jenkins и доступ к Maven Central.
Полноценную Maven-сборку, настоящий JUnit/Checkstyle и Jenkins нужно запустить
на вашем ПК. Никакие логи успешной сборки Jenkins не подделывались.
