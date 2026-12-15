# Ça mijote — Cahier des charges

## 1. Vision
Savoir à l'avance ce qu'on mange, sans y penser. L'app envoie une notification 1h avant chaque repas avec le plat et le dessert, puis une notification fun. Les plats s'ajoutent en tapant ou à la voix, et le planning peut être partagé à deux. On ne planifie que la semaine en cours et la suivante.

## 2. Phases

| Phase | Contenu | Release |
|---|---|---|
| 0 | Squelette du projet, qualité, CI, GitHub Page de téléchargement | v0.1.0 |
| 1 | Onboarding, réglages, bibliothèque de plats, planning sur 2 semaines, notifs menu et fun | v0.2.0 |
| 2 | Ajout à la voix (SpeechRecognizer + parseur maison) | v0.3.0 |
| 3 | Rappels de préparation, mode gamelle, liste de courses, actions dans les notifs, widget | v0.4.0 |
| 4 | Planning partagé (Firebase, gratuit) | v0.5.0 |
| 5 | Fun : roulette dessert, série, badges, mascotte, note post-repas, stats | v1.0.0 |

---

## 3. Phase 0 : Squelette, CI et page de téléchargement

- Projet multi-module `:app`, `:data`, `:domain`, avec un catalogue de versions, ktlint, detekt et `.editorconfig`.
- Package `fr.jarod.camijote`, nom affiché « Ça mijote ».
- Thème Material 3 avec couleurs dynamiques (Android 12+) et une palette chaude de repli (tons orange et crème).

**CI GitHub Actions**
- `ci.yml` : à chaque push ou PR sur `main`, lance `ktlintCheck`, `detekt`, `test` et `assembleDebug`.
- `release.yml` : à chaque tag `v*`, construit l'APK release signé, le renomme **`ca-mijote.apk`** (nom fixe) et crée une GitHub Release avec des notes générées automatiquement.
- Signature : le keystore est stocké en secret, encodé en base64 (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). Rédiger un `docs/RELEASE.md` qui explique comment générer le keystore et le mettre en secret.
- Le `versionCode` et le `versionName` sont dérivés du tag.

**GitHub Page** (dossier `docs/site/`, déployé via Actions vers Pages)
- Une page unique, statique et responsive, sans framework : logo, slogan, 3 captures, gros bouton « Télécharger l'APK ».
- Le bouton pointe vers `https://github.com/<owner>/<repo>/releases/latest/download/ca-mijote.apk`. Il désigne donc toujours la dernière version, sans rien modifier.
- La page affiche le numéro de la dernière version, récupéré via l'API GitHub `releases/latest` (en JS, avec repli silencieux en cas d'échec).
- Elle contient un mini-guide « Autoriser les sources inconnues » et un lien vers le changelog (page Releases).

---

## 4. Modèle de domaine (`:domain`)

```kotlin
enum class MealSlot { BREAKFAST, LUNCH, SNACK, DINNER }

data class MealSchedule(
    val slot: MealSlot,
    val enabled: Boolean,
    val weekdayTime: LocalTime,
    val weekendTime: LocalTime,
)

data class Settings(
    val schedules: List<MealSchedule>,
    val reminderLeadMinutes: Int,      // 60 par défaut
    val funTone: FunTone,              // SOBRE, DROLE, DRAMATIQUE, CHEF
    val funNotificationEnabled: Boolean,
    val householdSize: Int,
)

enum class DishCategory { PASTA, MEAT, FISH, VEGGIE, SOUP, SALAD, PIZZA, EGG, DESSERT, OTHER }

data class Dish(
    val id: DishId,
    val name: String,
    val category: DishCategory,
    val tags: Set<DishTag>,            // RAPIDE, GAMELLE, BATCH, ...
    val prepSteps: List<PrepStep>,     // phase 3
    val ingredients: List<Ingredient>, // phase 3
)

data class PrepStep(val label: String, val minutesBeforeMeal: Int) // ex. "Décongeler", 720

data class PlannedMeal(
    val date: LocalDate,
    val slot: MealSlot,
    val main: DishRef?,      // id + nom recopié (dénormalisé, utile pour le partage)
    val dessert: DishRef?,
    val note: String?,
)
```

**Règle de la fenêtre de planning.** Seules la semaine ISO en cours et la suivante sont modifiables. Les semaines passées sont purgées au démarrage de l'app et par un worker quotidien. Cette règle vit dans le domaine (`PlanningWindow`), qui est testé.

---

## 5. Phase 1 : MVP

**Onboarding** (3 écrans, une seule fois)
1. Bienvenue et activation de la permission de notifications (Android 13+).
2. Horaires des repas : un interrupteur par repas, une heure pour la semaine et une pour le week-end. Valeurs par défaut : 7h30 / 12h30 / 16h30 (désactivé) / 19h30, et le week-end 9h30 / 13h / 16h30 / 20h.
3. Délai du rappel et ton des notifs fun.

**Écrans principaux** (barre de navigation du bas)
- **Planning** : deux onglets, « Cette semaine » et « Semaine pro ». Chaque jour est une carte avec ses créneaux actifs ; un tap sur un créneau ouvre une feuille d'édition (plat + dessert choisis dans la bibliothèque ou créés à la volée, plus une note). Un bouton duplique la semaine en cours vers la suivante.
- **Plats** : la bibliothèque, avec recherche, filtre par catégorie, ajout, modification et suppression.
- **Réglages** : les éléments de l'onboarding, modifiables, plus une notif de test.

**Notifications**
- Deux canaux : `menu` (importance haute) et `fun` (importance par défaut).
- Notif menu, au moment du repas moins le délai : titre « 🍝 Déj dans 1h », texte « Lasagnes + Tiramisu », style BigText avec la note.
- Notif fun : 5 min avant le repas (ou juste après la notif menu, selon un réglage). Elle est tirée de `assets/fun_messages.json` :
  ```json
  { "DROLE": { "PASTA": ["Les {plat} t'attendent. Elles commencent à douter de ton amour."], "ANY": ["..."] } }
  ```
  Les variables disponibles sont `{plat}`, `{dessert}` et `{repas}`. On n'utilise jamais une phrase parmi les 10 dernières envoyées (historique stocké dans DataStore). Il faut au moins 15 phrases par ton dans `ANY`, plus quelques phrases par catégorie.
- Un créneau vide n'envoie rien en phase 1 (la phase 5 ajoutera « Pas de plan ? »).

**Planification** (`domain` : `NextRemindersCalculator`, testé)
- Fonction pure : `(settings, plannedMeals, now) -> List<ReminderEvent>` triée.
- Côté app, `ReminderScheduler` programme seulement le prochain événement. Quand il se déclenche, le receiver affiche la notif puis reprogramme l'événement suivant.
- `AlarmManager.setWindow` avec une fenêtre de 5 min, ce qui évite la permission d'alarme exacte. Si l'utilisateur accorde `SCHEDULE_EXACT_ALARM`, on utilise `setExactAndAllowWhileIdle`.
- On reprogramme à chaque modification du planning ou des réglages, ainsi que sur `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED` et `MY_PACKAGE_REPLACED`.

---

## 6. Phase 2 : Ajout à la voix

**Entrée**
- Un FAB micro sur l'écran Planning.
- `SpeechRecognizer` en `fr-FR`. On utilise `createOnDeviceSpeechRecognizer()` si `isOnDeviceRecognitionAvailable`, sinon le recognizer par défaut, et `RecognizerIntent` en dernier recours.
- Pendant l'écoute, une UI propre à l'app : onde animée, texte partiel affiché en direct, bouton Stop.
- La permission `RECORD_AUDIO` est demandée au premier usage, avec une explication.
- Sous le micro, un exemple est affiché : « Ex : Mercredi midi, poulet curry, dessert yaourt ».

**Parseur** (`domain` : `VoiceMealParser`, sans aucune dépendance Android)
```kotlin
fun parse(text: String, today: LocalDate, now: LocalTime, settings: Settings, library: List<Dish>): List<ParsedMeal>
```
1. Normalisation : minuscules, accents conservés mais comparaison insensible aux accents, ponctuation retirée.
2. Découpage en segments à chaque marqueur de jour ou de repas, ce qui permet de dicter plusieurs repas d'un coup.
3. Dans chaque segment :
   - **Jour** : `lundi…dimanche` (prochaine occurrence dans la fenêtre), `aujourd'hui`, `demain`, `après-demain`, `ce soir`, `ce midi`, `ce matin`.
   - **Repas** : `matin|petit-déj|petit déjeuner` → BREAKFAST ; `midi|déj|déjeuner` → LUNCH ; `goûter|quatre heures` → SNACK ; `soir|dîner|souper` → DINNER.
   - **Dessert** : tout ce qui suit `dessert|en dessert|et après|puis`.
   - **Plat** : le reste, débarrassé des mots parasites (`on mange`, `je pense`, `genre`, `un|une|des|du|de la|le|la|les|et`…).
4. Valeurs par défaut : sans jour, aujourd'hui. Sans repas, le prochain créneau actif à venir. Sans dessert, `null`.
5. Correspondance approximative avec la bibliothèque : similarité normalisée de Levenshtein ou Jaro-Winkler, seuil à 0,8. Si ça correspond, on prend le plat existant ; sinon on crée un nouveau plat de catégorie OTHER.
6. Une date hors de la fenêtre de 2 semaines est signalée par une erreur dans le résultat, sans crash.

**Cas de test obligatoires**

| Entrée | Attendu |
|---|---|
| « mercredi midi poulet curry dessert yaourt » | mer., LUNCH, Poulet curry, Yaourt |
| « ce soir pâtes carbo » | aujourd'hui, DINNER, Pâtes carbo, — |
| « demain matin pancakes » | demain, BREAKFAST, Pancakes |
| « lundi soir pizza et en dessert une glace » | lun., DINNER, Pizza, Glace |
| « lundi soir pizza mardi midi salade » | 2 repas |
| « poulet cari » + « Poulet curry » dans la bibliothèque | correspond à Poulet curry |
| « je pense qu'on mange genre des lasagnes jeudi soir » | jeu., DINNER, Lasagnes |
| « salade » à 15h, avec le goûter désactivé | aujourd'hui, DINNER |
| « » ou du bruit | liste vide, erreur `NothingUnderstood` |

**Confirmation.** Une bottom sheet liste les repas compris. Chaque ligne est éditable (jour, repas, plat, dessert) et peut être supprimée. On valide avec ✅ ; rien n'est enregistré sans confirmation. Si le jour ou le repas manque, on affiche des puces de choix plutôt qu'une erreur.

---

## 7. Phase 3 : Fonctions utiles

- **Rappels de préparation** : définis sur le plat (`PrepStep`). Ils sont intégrés au `NextRemindersCalculator` et envoyés sur le canal `prep` : « 🧊 Pense à décongeler le poulet pour demain midi ».
- **Mode gamelle** : un réglage par jour (« jours au bureau ») avec une heure de rappel la veille au soir : « 🥡 Prépare ta gamelle : Poulet curry ».
- **Actions dans la notif menu** : « Décaler 30 min » (reprogramme), « Je mange autre chose » (ouvre l'éditeur du créneau), « Voir » (ouvre le jour).
- **Liste de courses** : ingrédients optionnels sur les plats (nom, quantité, unité). Un écran génère la liste pour la semaine en cours ou la suivante, agrège les quantités identiques, permet de cocher et d'ajouter des articles libres, et de partager le texte via Intent.
- **Widget Glance** : « Prochain repas : Curry 🍛 dans 2h15 », plus un bouton micro qui ouvre directement la saisie vocale.
- **Raccourci d'app** (appui long sur l'icône) : « Dicter un menu ».

---

## 8. Phase 4 : Planning partagé (Firebase gratuit uniquement)

- Firebase Auth anonyme, connectée de façon silencieuse.
- **Foyer** : on crée un foyer, ce qui génère un code de 6 caractères (sans 0/O ni 1/I) et un QR code, ou on rejoint un foyer en saisissant ou en scannant ce code. Un foyer peut aussi être quitté.
- Structure Firestore :
  ```
  households/{householdId}            { code, memberUids[], createdAt }
  households/{householdId}/weeks/{yyyy-Www}/meals/{yyyy-MM-dd_SLOT}
      { main:{id,name}?, dessert:{id,name}?, note?, updatedBy, updatedAt }
  ```
- Les règles de sécurité limitent la lecture et l'écriture aux `memberUids`. Pour rejoindre, on passe par une transaction qui ajoute son uid via une collection `joinCodes/{code}` → `householdId`. Les règles sont versionnées dans `firebase/firestore.rules`.
- Source de vérité : Firestore, avec son cache hors ligne activé. Room garde la bibliothèque de plats, qui reste personnelle. Les repas partagés portent le nom des plats en dénormalisé.
- **Purge** : les TTL Firestore sont payants, donc on n'en utilise pas. Au démarrage et une fois par jour (WorkManager), on supprime les documents `weeks` antérieurs à la semaine en cours. C'est idempotent, et les deux téléphones peuvent purger en même temps sans problème.
- Chaque téléphone programme ses propres alarmes à partir des données synchronisées, avec un listener temps réel. Il n'y a ni Cloud Functions ni FCM.
- Le mode solo continue de fonctionner sans Firebase : le repository bascule entre la source locale et la source distante.
- `google-services.json` n'est jamais commité ; la CI le reçoit depuis le secret `GOOGLE_SERVICES_JSON`.

---

## 9. Phase 5 : Fun

- **Roulette du dessert ou du plat** : une animation de machine à sous qui tire un élément de la bibliothèque, depuis un créneau vide.
- **« Pas de plan ? »** : si un créneau est vide, la notif propose un plat au hasard, avec les actions « OK » et « Autre ».
- **Série** : nombre de jours consécutifs avec un planning complet, avec 1 joker par semaine. Pas de culpabilisation.
- **Badges**, calculés dans le domaine : Roi des pâtes (10 plats PASTA), Explorateur (5 nouveaux plats dans le mois), Batch cooker, Lève-tôt (10 petits-déj planifiés), Duo (premier repas partagé).
- **Mascotte** : une petite marmite, dessinée en Compose ou en vectoriel, dont l'humeur change (affamée avant le repas, contente après, endormie la nuit).
- **Note post-repas** : 30 min après le repas, une notif « C'était comment ? » avec 3 actions emoji (😋 😐 🤢), sans ouvrir l'app.
- **Stats** : plats les plus mangés, plats préférés (selon les notes), répartition par catégorie.

---

## 10. Hors scope
Comptes avec e-mail, iOS, recettes complètes, informations nutritionnelles, publicités, IA cloud payante.
