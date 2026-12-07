<p align="center">
  <img src="FigmaDesign/icon.svg" width="110" alt="Learnstagram logo"/>
</p>

<h1 align="center">Learnstagram</h1>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="FigmaDesign/tagline-dark.svg">
    <img src="assets/tagline-light.svg" width="640" alt="Don't doomscroll. Knowledge-scroll."/>
  </picture>
</p>


<p align="center">
  <img src="https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 7.0+"/>
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin and Jetpack Compose"/>
  <img src="https://img.shields.io/badge/UI-Material%20Design%203-6750A4?logo=materialdesign&logoColor=white" alt="Material Design 3"/>
  <img src="https://img.shields.io/badge/API%20keys-none%20required-brightgreen" alt="No API keys required"/>
  <img src="https://img.shields.io/badge/PRs-welcome-blue" alt="PRs welcome"/>
</p>

Learnstagram is an open-source knowledge discovery app for Android. It turns learning into a vertical, endless feed: swipe through scientific processes, algorithms, word origins, paradoxes, experiments, historical artifacts, wildlife, artworks, landmarks, and discoveries from across the open internet.

It brings together multiple open knowledge repositories in one place and presents interesting topics as bite-sized cards you can explore at your own pace.

There are no proprietary API keys or subscriptions, no content creators to follow, no algorithm-driven entertainment feed, and no need to decide what to learn next. Just open knowledge, one swipe at a time.

---
<p align="center">
  <a href="https://github.com/buildsbyAayush/learnstagram/releases/tag/v1.0.0">
    <img src="https://img.shields.io/badge/Download-APK%20v1.0.0-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Download Learnstagram APK"/>
  </a>
</p>
## Table of contents

- [Screenshots](#screenshots)
- [Features](#features)
- [Open knowledge sources](#open-knowledge-sources)
- [Content discovery](#content-discovery)
- [Getting started](#getting-started)
- [Tech stack](#tech-stack)
- [Project structure](#project-structure)
- [Contributing](#contributing)
- [Author](#author)
- [License](#license)

---

## Screenshots

<table align="center">
  <tr>
    <td align="center"><img src="Screenshots/explore.png" width="200" alt="Explore feed"/><br/><sub><b>Explore</b></sub></td>
    <td align="center"><img src="Screenshots/insights.png" width="200" alt="Learning insights"/><br/><sub><b>Learning insights</b></sub></td>
    <td align="center"><img src="Screenshots/lightmode.png" width="200" alt="Light mode"/><br/><sub><b>Light mode</b></sub></td>
    <td align="center"><img src="Screenshots/darkmode.png" width="200" alt="Dark mode"/><br/><sub><b>Dark mode</b></sub></td>
  </tr>
</table>

---

## Features

### Knowledge feed

- An infinite vertical feed inspired by short-form video apps.
- Concepts, scientific processes, algorithms, experiments, paradoxes, and more.
- Content gathered from multiple open knowledge repositories.
- Background loading and lookahead preloading for smooth scrolling.
- A diverse mix of content types to keep discovery interesting.

###  Explore and interact

- **Like** topics to personalize future recommendations.
- **Dislike** topics to see fewer similar subjects.
- **Long-press** any word in a card's title or summary to discover related topics.
- Tap **Read more** to open the full entry and visit its original source.
- Discover connections between different fields of knowledge.

###  Make it yours

- Choose your country or region to influence content discovery.
- Pick a reading depth: **Kids**, **Teens**, **Adults**, or **Deep Dive**.
- Enable or disable individual knowledge domains and academic fields.
- Choose which open knowledge repositories contribute to your feed.
- Browse a three-level taxonomy: Category → Field → Specific Topic.

### Learning insights

- Track the time you spend exploring knowledge.
- Keep a record of previously explored cards.
- View daily and weekly learning activity.
- Preferences, history, and statistics are stored locally on your device.

###  Lightweight by design

- No proprietary API keys.
- No mandatory account or subscription.
- Local Room database for persistent app data.
- Bounded image caching and automatic cleanup of older feed content.
- Built with Kotlin and Jetpack Compose.

---

## Open knowledge sources

Learnstagram brings together information and media from independent open knowledge projects and public APIs.

| Source | What it provides |
| ------ | ---------------- |
| [Wikipedia](https://www.wikipedia.org/) | Encyclopedic knowledge, concepts, processes, and events |
| [Wiktionary](https://www.wiktionary.org/) | Word definitions, etymologies, and usage examples |
| [Wikidata](https://www.wikidata.org/) | Structured knowledge and interconnected entities |
| [Wikimedia Commons](https://commons.wikimedia.org/) | Openly licensed photographs and media |
| [Wikivoyage](https://www.wikivoyage.org/) | Places, landmarks, and cultural heritage |
| [NASA Image and Video Library](https://images.nasa.gov/) | Astronomy, space missions, and scientific imagery |
| [The Metropolitan Museum of Art](https://www.metmuseum.org/) | Artworks and historical artifacts |
| [GBIF](https://www.gbif.org/) | Biodiversity and wildlife observations |
| [OpenAlex](https://openalex.org/) | Academic publications and research information |

> **Attribution:** Learnstagram uses publicly accessible APIs to retrieve information. Content and media remain attributed to their respective sources and are subject to their individual licensing and usage terms.

---

## Content discovery

Learnstagram organizes what you discover with a hierarchical taxonomy:

**Category → Field → Specific Topic**

The taxonomy lives in [`app/src/main/assets/taxonomy.json`](app/src/main/assets/taxonomy.json) and currently includes:

- 35 primary knowledge domains
- 26 specialized academic disciplines
- 1,500+ fields and specific topic entries

The feed also balances different types of knowledge:

`Process` · `Algorithm` · `Word & Definition` · `Paradox` · `Experiment` · `Law & Principle` · `Artifact` · `Species` · `Space & Mission` · `Artwork & Style` · `Place & Landmark` · `Research`

This moves the feed beyond generic encyclopedia summaries and toward specific, interesting things worth discovering.

---

## Getting started

### Requirements

- Android Studio with the Android SDK configured
- JDK 11
- Android 7.0 (API 24) or newer on the target device
- Compile SDK 36

### Build

```bash
git clone https://github.com/buildsbyAayush/learnstagram.git
cd learnstagram
./gradlew assembleDebug
```

You can also open the cloned project directly in Android Studio. Install and run the debug build from there, or use the Android Debug Bridge:

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## Tech stack

| Component | Technology |
| --------- | ---------- |
| Language | Kotlin |
| UI | Jetpack Compose |
| Design | Material Design 3 |
| Networking | Ktor Client |
| Serialization | Kotlinx Serialization |
| Image loading | Coil 3 |
| Local database | Room |
| Dependency processing | KSP |
| Navigation | Navigation Compose |

---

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

---

## Contributing

Learnstagram is open source, and contributions are welcome.

-  **Found a bug?** Open an [issue](https://github.com/buildsbyAayush/learnstagram/issues).
-  **Have an idea?** Share it through the issue tracker.
-  **Want to contribute?** Fork the repository, create a branch, and submit a pull request.

---

## Author

Built with care by [**Aayush Parajuli**](https://github.com/buildsbyAayush).

- GitHub: [@buildsbyAayush](https://github.com/buildsbyAayush)
- Project: [Learnstagram](https://github.com/buildsbyAayush/learnstagram)
- Support: [Buy Me Momo](https://buymemomo.com/aayushparajuli)

---

## License

See the [LICENSE](LICENSE) file for licensing information.

---

<p align="center">
  <b>Learn something new. Every swipe.</b>
</p>
