# IosMus — 1-қадам: Главная беті + ExoPlayer/FFmpeg

## Репо жағдайы
github.com/enakypbek099-bot/IosMus — қазір ішінде тек `.gitignore` (Android үлгісі) бар. Код жоқ.

## Қалай қосу
1. Android Studio → New Project → **Empty Activity** (Compose).
   Name: `IosMus`, Package: `com.iosmus.app`, Min SDK: **26**.
2. Репоны клондап, жобаны сол папкаға жаса (немесе жобаны жасап, кейін `git remote add origin ...`).
3. Осы архивтегі файлдарды сол жолдарымен көшір (бар файлдарды ауыстыр):
   - `app/src/main/AndroidManifest.xml`
   - `app/src/main/res/values/themes.xml`
   - `app/src/main/java/com/iosmus/app/**` (шаблонның `ui/theme` папкасын өшіруге болады)
4. `app/build.gradle.kts` ішіндегі `dependencies { ... }` блогына қос:

```kotlin
implementation("androidx.media3:media3-exoplayer:1.10.1")
implementation("androidx.media3:media3-session:1.10.1")
implementation("io.github.anilbeesetti:nextlib-media3ext:1.10.1-0.13.0") // FFmpeg декодері
implementation("androidx.compose.material:material-icons-extended")
```
(Compose BOM, material3, activity-compose шаблонда бар болуы керек.)

5. Run. "+" батырмасы арқылы әндерді таңда.

## Не істейді
- Главная: тақырып, "Исполнители" (үлкен шыны карточкалар, сырғанайды), астында жанр қатарлары.
- Карточканы бассаң — сол автордың әндері бар бет ашылады.
- Төменде мини-плеер және 4 табтың панелі (Главная / Медиатека / Плейлисты / Поиск). Қалған 3 таб — әзірше бос.
- Дыбыс: Web Audio жоқ. ExoPlayer + FFmpeg декодері (NextLib), эффект/эквалайзер/долби жоқ.

## Ескерту
- NextLib лицензиясы GPL-3.0: қолданбаны басқаларға таратсаң, өз кодыңды да GPL ашуың керек. Жеке қолданысқа проблема жоқ.
- Код компиляциядан өтіп тексерілмеген (мен жерде Android SDK жоқ). Қате шықса, Build ішіндегі мәтінді жібер.
