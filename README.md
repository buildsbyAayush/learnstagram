<<<<<<< HEAD
# Learnstagram

**Don't doomscroll. Knowledge-scroll.**

An open-source, lightweight Android knowledge discovery app built with **Kotlin** and **Jetpack Compose**. Swipe vertically through a TikTok-style reel of curated concepts, scientific processes, algorithms, word definitions & etymologies, paradoxes, historical artifacts, wildlife species, artworks, and deep-space photography sourced directly from open knowledge repositories.

---

## Key Features

- **Vertical Infinite Knowledge Reel**: Smooth `VerticalPager` feed with single-hop fast batching, background multi-source enrichment, and automatic lookahead preloading.
- **3-Level Hierarchical Taxonomy (`Category → Field → Specific Topic`)**: Backed by `app/src/main/assets/taxonomy.json` with 35 primary domains, 26 specialized academic disciplines, and 1,500+ fields—resolving concrete processes, algorithms, experiments, paradoxes, and artifacts rather than bare overview articles.
- **Content-Type Diversity**: Balances feed cards across `Process`, `Algorithm`, `Word & Definition`, `Paradox`, `Experiment`, `Law & Principle`, `Artifact`, `Species`, `Space & Mission`, `Artwork & Style`, `Place & Landmark`, and `Research`.
- **Interactive Learning Gestures**:
  - **Double-tap** or tap **Like** to reinforce topics and categories you enjoy.
  - Tap **Dislike** to tune out subjects you want to see less often.
  - **Long-press any word** in a card title or summary to immediately jump to the nearest topic card about that word.
  - Tap **Read more** to lazily load the full formatted entry and open the original source.
- **Regional, Age & Source Controls**: Configure your country (Asia including Nepal, Europe, Americas, Africa, Oceania), reading depth (`Kids`, `Teens`, `Adults`, `Deep Dive`), enabled domains/fields, and active open repositories.
- **Lightweight Ephemeral Caching**: Keeps Coil 3 memory/disk usage bounded and automatically purges cards older than 20 posts behind your active position.
- **Daily & Weekly Insights**: Local Room tracking for time spent learning and cards explored.

---

## Open Knowledge Sources

Learnstagram queries open-access public APIs with zero proprietary API keys required:

1. **Wikipedia** (`en.wikipedia.org` / `simple.wikipedia.org`) — encyclopedic concepts, processes, experiments, and events.
2. **Wiktionary** (`en.wiktionary.org`) — word definitions, etymologies, and usage examples.
3. **Wikidata & Wikimedia Commons** (`wikidata.org`) — structured knowledge graph entities and verified media.
4. **Wikivoyage** (`en.wikivoyage.org`) — notable landmarks, heritage sites, and world places.
5. **NASA Image & Video Library** (`images-api.nasa.gov`) — deep space missions, nebulae, and astronomy photography.
6. **The Metropolitan Museum of Art Open Access** (`collectionapi.metmuseum.org`) — museum artworks and historical artifacts.
7. **GBIF** (`api.gbif.org`) — biodiversity and regional wildlife observations.
8. **OpenAlex** (`api.openalex.org`) — peer-reviewed research abstracts.

---

## Architecture & Project Structure

```text
app/src/main/
├── assets/
│   └── taxonomy.json                  # Hierarchical categories, fields, content types & seed pools
└── java/com/example/
    ├── LearnstagramApp.kt             # Application singleton (Coil 3, Room, Ktor, Taxonomy)
    ├── MainActivity.kt                # Single-activity Compose host & Navigation routes
    ├── data/
    │   ├── local/
    │   │   ├── AppDatabase.kt         # Room database ("learnstagram_knowledge_db")
    │   │   ├── LearnstagramDao.kt     # Queries for weights, seen history, preferences, usage
    │   │   └── Entities.kt            # Room entities
    │   ├── remote/
    │   │   ├── KnowledgeApiClient.kt  # Ktor HTTP client for all open knowledge APIs
    │   │   ├── WikiApiModels.kt       # Wikipedia / Wikidata / Wiktionary DTOs
    │   │   └── ExternalSourceModels.kt# NASA / The Met / GBIF / OpenAlex / Wiktionary DTOs
    │   ├── repository/
    │   │   └── FeedRepository.kt      # Fast batching, enrichment, diversification & Room sync
    │   └── taxonomy/
    │       └── TaxonomyRepository.kt  # JSON loader & engaging sub-topic resolver
    ├── domain/
    │   └── DomainModels.kt            # Core models, countries list, and LearnstagramCatalog
    └── ui/
        ├── FeedViewModel.kt           # StateFlow state holder & infinite scroll buffer engine
        ├── components/                # WordTappableText, ReadMoreSheet, InsightsBarChart, etc.
        ├── screens/
        │   ├── LearnstagramFeedScreen.kt
        │   └── SettingsScreen.kt
        └── theme/                     # Material 3 ColorScheme, Typography & Shapes
```

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material Design 3
- **Networking**: Ktor Client (`ktor-client-android`, `kotlinx-serialization`)
- **Images**: Coil 3 (`coil-compose`, `coil-network-ktor3`)
- **Persistence**: Room (`room-ktx`, KSP)
- **Navigation**: Navigation Compose (type-safe routes)

---

## Building Locally

1. Open the project in **Android Studio** (or build via CLI with Android SDK configured).
2. Sync Gradle (`compileSdk 36`, `minSdk 24`, JVM 11).
3. Run `./gradlew assembleDebug` (or `gradle assembleDebug`).

---

## Author & Links

- **Built with 🤎 by Aayush Parajuli**
- GitHub: [github.com/buildsbyAayush/learnstagram](https://github.com/buildsbyAayush/learnstagram)
- Support: [buymemomo.com/aayushparajuli](https://buymemomo.com/aayushparajuli)
=======
# learnstagram
An open-source knowledge discovery app. A TikTok-like feed, powered by Wikipedia, encyclopedias, and the open internet.
>>>>>>> 357379ebaf4abdf4fedd74f2159d87417b6e1dfd
