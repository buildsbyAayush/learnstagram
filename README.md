&#x20;\<p align="center">   \<img src="FigmaDesign/icon.svg" width="110" alt="Learnstagram logo"/> \</p>

\<h1 align="center">Learnstagram\</h1>

\<p align="center">Don't doomscroll. Knowledge-scroll.\</p>

Learnstagram is an open-source knowledge discovery app for Android. It turns learning into a vertical, endless feed. Swipe through scientific processes, algorithms, word origins, paradoxes, experiments, historical artifacts, wildlife, artworks, landmarks, and discoveries from across the open internet.

It brings together multiple open knowledge repositories in one place, presenting interesting topics as bite-sized cards that you can explore at your own pace.

There are no proprietary API keys or subscriptions required. No content creators to follow, no algorithm-driven entertainment feed, and no need to decide what to learn next. Just open knowledge, one swipe at a time.

## Screenshots

\<!-- Replace these with your actual screenshots once uploaded -->

\<p align="center">   \<img src="screenshots/feed.png" width="24%" alt="Knowledge feed"/>   \<img src="screenshots/read-more.png" width="24%" alt="Reading an article"/>   \<img src="screenshots/settings.png" width="24%" alt="Personalization settings"/>   \<img src="screenshots/insights.png" width="24%" alt="Learning insights"/> \</p>

## What's in it

**Knowledge feed**

- An infinite vertical feed inspired by short-form video apps.
- Discover concepts, scientific processes, algorithms, experiments, paradoxes, and more.
- Content gathered from multiple open knowledge repositories.
- Automatic background loading and lookahead preloading for a smooth browsing experience.
- Diverse content types to keep discovery interesting.

**Explore and interact**

- Like topics to help personalize future recommendations.
- Dislike topics to see fewer similar subjects.
- Long-press any word in a card's title or summary to discover related topics.
- Open Read more to explore the full entry and visit its original source.
- Discover connections between different fields of knowledge.

**Make it yours**

- Choose your country or region to influence content discovery.
- Select your preferred reading depth: Kids, Teens, Adults, or Deep Dive.
- Enable or disable individual knowledge domains and academic fields.
- Customize which open knowledge repositories contribute to your feed.
- Explore a three-level taxonomy: Category → Field → Specific Topic.

**Learning insights**

- Track the time you spend exploring knowledge.
- Keep a record of previously explored cards.
- View daily and weekly learning activity.
- Local storage for preferences, history, and learning statistics.

**Lightweight by design**

- No proprietary API keys.
- No mandatory account or subscription.
- Local Room database for persistent app data.
- Bounded image caching and automatic cleanup of older feed content.
- Built with Kotlin and Jetpack Compose.

## Open knowledge sources

Learnstagram brings together information and media from independent open knowledge projects and public APIs.

| Source                                                       | What it provides                                        |
| ------------------------------------------------------------ | ------------------------------------------------------- |
| [Wikipedia](https://www.wikipedia.org/)                      | Encyclopedic knowledge, concepts, processes, and events |
| [Wiktionary](https://www.wiktionary.org/)                    | Word definitions, etymologies, and usage examples       |
| [Wikidata](https://www.wikidata.org/)                        | Structured knowledge and interconnected entities        |
| [Wikimedia Commons](https://commons.wikimedia.org/)          | Openly licensed photographs and media                   |
| [Wikivoyage](https://www.wikivoyage.org/)                    | Places, landmarks, and cultural heritage                |
| [NASA Image and Video Library](https://images.nasa.gov/)     | Astronomy, space missions, and scientific imagery       |
| [The Metropolitan Museum of Art](https://www.metmuseum.org/) | Artworks and historical artifacts                       |
| [GBIF](https://www.gbif.org/)                                | Biodiversity and wildlife observations                  |
| [OpenAlex](https://openalex.org/)                            | Academic publications and research information          |

Learnstagram uses publicly accessible APIs to retrieve information. Content and media remain attributed to their respective sources and are subject to their individual licensing and usage terms.

## Content discovery

Learnstagram uses a hierarchical taxonomy to organize what you discover.

**Category → Field → Specific Topic**

The taxonomy is stored in `app/src/main/assets/taxonomy.json` and currently includes:

- 35 primary knowledge domains.
- 26 specialized academic disciplines.
- 1,500+ fields and specific topic entries.

The feed also balances different types of knowledge, including:

`Process` · `Algorithm` · `Word & Definition` · `Paradox` · `Experiment` · `Law & Principle` · `Artifact` · `Species` · `Space & Mission` · `Artwork & Style` · `Place & Landmark` · `Research`

This helps move beyond generic encyclopedia summaries and towards specific, interesting things worth discovering.

## Building it

Clone the repository and open it in Android Studio, or build directly from the terminal.

```bash
git clone https://github.com/buildsbyAayush/learnstagram.git
cd learnstagram
./gradlew assembleDebug
```

**Requirements**

- Android Studio with Android SDK configured.
- JDK 11.
- Android 7.0 (API 24) or newer.
- Compile SDK 36.

Install and run the debug build using Android Studio or the Android Debug Bridge.

## Tech stack

| Component             | Technology            |
| --------------------- | --------------------- |
| Language              | Kotlin                |
| UI                    | Jetpack Compose       |
| Design                | Material Design 3     |
| Networking            | Ktor Client           |
| Serialization         | Kotlinx Serialization |
| Image loading         | Coil 3                |
| Local database        | Room                  |
| Dependency processing | KSP                   |
| Navigation            | Navigation Compose    |

## Project structure

```text
app/src/main/
├── assets/
│   └── taxonomy.json
└── java/com/example/
    ├── LearnstagramApp.kt
    ├── MainActivity.kt
    ├── data/
    │   ├── local/
    │   │   ├── AppDatabase.kt
    │   │   ├── LearnstagramDao.kt
    │   │   └── Entities.kt
    │   ├── remote/
    │   │   ├── KnowledgeApiClient.kt
    │   │   ├── WikiApiModels.kt
    │   │   └── ExternalSourceModels.kt
    │   ├── repository/
    │   │   └── FeedRepository.kt
    │   └── taxonomy/
    │       └── TaxonomyRepository.kt
    ├── domain/
    │   └── DomainModels.kt
    └── ui/
        ├── FeedViewModel.kt
        ├── components/
        ├── screens/
        │   ├── LearnstagramFeedScreen.kt
        │   └── SettingsScreen.kt
        └── theme/
```

## Helping out

Learnstagram is an open-source project, and contributions are welcome.

- Found a bug? Open an [Issue](https://github.com/buildsbyAayush/learnstagram/issues).
- Have an idea? Share it through the issue tracker.
- Want to contribute? Fork the repository and submit a pull request.

## Author

Built with care by [**Aayush Parajuli**](https://github.com/buildsbyAayush).

- GitHub: [@buildsbyAayush](https://github.com/buildsbyAayush)
- Project: [Learnstagram](https://github.com/buildsbyAayush/learnstagram)
- Support: [Buy Me Momo](https://buymemomo.com/aayushparajuli)

## License

See the [LICENSE](LICENSE) file for licensing information.

---

\<p align="center">
&#x20; \<b>Learn something new. Every swipe.\</b>
\</p>
