# Ça mijote — instructions pour Claude Code

App Android de rappel de repas : notif 1h avant chaque repas (plat + dessert) + notif fun, ajout de plats à la voix, planning partagé (semaine en cours + suivante). Cahier des charges complet : `SPEC.md`. Toujours lire la section de la phase en cours avant de coder.

## Stack (ne pas dévier sans demander)
- Kotlin, Jetpack Compose, Material 3, minSdk 26, target/compileSdk 36
- Architecture : Clean Architecture + MVVM, flux de données unidirectionnel
- DI : Hilt · Persistance : Room + DataStore · Async : Coroutines/Flow
- Sérialisation : kotlinx.serialization · Dates : java.time
- Partage (phase 4) : Firebase Auth anonyme + Firestore (offre gratuite uniquement)
- Tests : JUnit 5 (domain), JUnit 4 + Robolectric si besoin (app), MockK, Turbine
- Qualité : ktlint + detekt, Gradle version catalog (`gradle/libs.versions.toml`)

## Modules
- `:domain` — Kotlin pur (AUCUNE dépendance Android). Modèles, interfaces de repository, use cases, parseur vocal, calcul des rappels.
- `:data` — Room, DataStore, Firestore, implémentations des repositories, mappers entity ↔ domain.
- `:app` — UI Compose, ViewModels, navigation, notifications, AlarmManager, receivers, widget, DI.

Dépendances : `app → data → domain`, `app → domain`. Jamais l'inverse.

## Règles de code clean
- Pas de logique métier dans les Composables ni dans les receivers : ils délèguent.
- ViewModel = un `StateFlow<XxxUiState>` (data class immuable) + fonctions `onXxx()` pour les événements. Effets ponctuels via `Channel`/`SharedFlow`.
- Composables d'écran en deux couches : `XxxRoute` (branche le ViewModel) + `XxxScreen` (stateless, prévisualisable avec `@Preview`).
- Use case uniquement s'il y a de la vraie logique ; sinon le ViewModel appelle le repository.
- Les entités Room et DTO Firestore ne sortent jamais de `:data`.
- Pas de `!!`, pas de `lateinit` hors injection, pas de `GlobalScope`.
- Le temps est injecté (`Clock`) : aucun `LocalDate.now()` en dur → testable.
- Erreurs : `Result`/sealed class dans le domaine, jamais d'exception silencieusement avalée.
- Fonctions courtes (~30 lignes max), noms explicites, pas de commentaires qui paraphrasent le code. KDoc sur les API publiques du domaine.
- Tous les textes UI dans `strings.xml` (FR). Couleurs/typo via le thème, jamais en dur.
- Pas de code mort, pas de TODO laissé sans issue associée.

## Tests (obligatoires)
- Tout le `:domain` est testé unitairement, en particulier le parseur vocal (cas listés dans SPEC.md) et le calcul des prochains rappels.
- Mappers et repositories de `:data` testés (Room in-memory).
- Un ViewModel = au moins les cas nominaux testés avec Turbine.
- Room : `exportSchema = true`, schémas versionnés dans `data/schemas`. Toute modif du schéma = nouvelle version + `Migration` explicite dans `Migrations.ALL` + test `MigrationTestHelper` (`data/.../db/MigrationTest.kt`). Jamais de `fallbackToDestructiveMigration`.

## Commandes
- Build : `./gradlew assembleDebug`
- Tests : `./gradlew test`
- Qualité : `./gradlew ktlintCheck detekt`
- Avant chaque commit : les trois doivent passer.

## Git
- Conventional Commits en anglais (`feat:`, `fix:`, `refactor:`, `test:`, `chore:`, `ci:`, `docs:`).
- Petits commits cohérents, un par fonctionnalité/étape.
- Toujours terminer le message de commit par :
  `Co-authored-by: QuentinKouz <quentinvegeto@gmail.com>`
- Release : tag `vX.Y.Z` → la CI construit et publie l'APK.

## Façon de travailler
- Une phase par session. Avant de coder : résumer le plan de la phase en quelques lignes.
- Après chaque étape : build + tests + lint, puis commit.
- En cas de doute sur un comportement produit : demander, ne pas inventer.
- Réponses courtes, en français.
