<p align="center">
  <img src="./docs/images/m3finances_icon.png" width="160" height="160" alt="M3Finances">
</p>

<h1 align="center">M3Finances</h1>

<p align="center">
  Français · <a href="#english">English</a>
</p>

---

## Français

M3Finances est une application Android de gestion de finances personnelles, dérivée de [Expense Manager](https://github.com/nkuppan/expensemanager) de Naveen Kumar Kuppan. Elle est écrite en Kotlin avec Jetpack Compose, Room et Koin, et ajoute des outils de suivi d'argent, une assistante IA et une sauvegarde dans le cloud.

### Fonctions

**Suivi quotidien**

- Comptes, dont les comptes Mobile Money, et transactions de revenu, de dépense ou de virement.
- Transactions scindées, catégories personnalisables et recherche.
- Budgets mensuels, hebdomadaires et quotidiens, avec leurs équivalences, et enveloppes.
- Analyses : solde, comparaison avec le mois précédent, tendance.
- Calendrier des transactions.
- Montants masquables sur l'accueil.

**Outils**

- Prêts et dettes dans les deux sens, remboursements partiels et rappels.
- Objectifs d'épargne.
- Paiements échelonnés, avec prévisions de fin selon l'échéance.
- Transactions récurrentes et transactions prévues, validées ou reportées à l'échéance.
- Liste de courses : cocher un article crée la transaction.
- Temps de travail : convertit un prix en heures de travail nécessaires.
- Convertisseur de devises, avec ta clé gratuite exchangerate-api.com.
- Alias PI-SPI à copier et partager, avec QR code.

**Intelligence artificielle (Google Gemini, avec ta propre clé)**

- Assistante de chat financière, à l'écrit ou à la voix.
- Analyse de reçus par photo.
- Détection des paiements Mobile Money (Wave, Orange Money, MTN MoMo, Moov Money, Djamo) dans les notifications, à valider avant de les enregistrer.
- Suggestion de catégorie à partir de la note d'une transaction.

**Données et notifications**

- Sauvegarde dans le cloud (Firebase) avec connexion Google, et sauvegardes datées conservées 7 jours.
- Restauration depuis le cloud, depuis un jour précis ou depuis un fichier, et export.
- Résumé quotidien, alertes de budget à 80 % et 100 %, rappels de dettes.
- Verrouillage de l'application, thèmes clair et sombre, raccourcis (nouvelle dépense, dettes, courses).
- Français et anglais.

### Installation

1. Ouvrir la page des [Releases](../../releases) et télécharger le dernier `M3Finances-v<version>.apk`.
2. Installer l'APK, en autorisant l'installation depuis cette source si Android le demande.
3. Pour l'assistante, l'analyse de reçus et la détection Mobile Money, enregistrer ta clé Gemini dans les réglages.
4. Pour détecter les paiements, accorder l'accès aux notifications à M3Finances dans les réglages d'Android.
5. Pour la sauvegarde, se connecter avec Google dans les réglages. La configuration est décrite dans [CLOUD_BACKUP_SETUP.md](CLOUD_BACKUP_SETUP.md).

**Android 8.0 ou plus est nécessaire, sur un appareil 64 bits (arm64).**

L'application demande l'accès à Internet, aux notifications, et au microphone uniquement pour la voix de l'assistante.

### Mises à jour

Chaque version porte un numéro `1.4.<build>`, et son numéro interne augmente à chaque build. Une nouvelle version s'installe par-dessus la précédente, sans désinstaller. L'APK est signé avec la clé fixe du dépôt (`keys/debug.keystore`), ce qui garde la même signature d'une version à l'autre.

### Compiler soi-même

Prérequis : JDK 19 et le SDK Android (plateforme 36).

```bash
./gradlew assembleDebug             # APK de débogage
./gradlew testDebugUnitTest         # tests unitaires
```

L'APK est produit dans `app/build/outputs/apk/debug/`. La variable `VERSION_NAME` fixe le nom de version.

L'intégration continue (`.github/workflows/build.yml`) compile et teste à chaque push, puis publie une release numérotée avec l'APK pour chaque push sur `main`.

**N'change ni l'identifiant de l'application (`com.naveenapps.expensemanager`) ni la clé de signature sans mettre à jour Firebase.** La connexion Google et la sauvegarde cloud reposent sur ces deux éléments.

### Limites connues

- APK de débogage, sans réduction de code, pour les appareils 64 bits (arm64) uniquement.
- Interface en français et en anglais seulement.
- Les réponses libres de l'assistante restent en français, quelle que soit la langue de l'application.
- L'IA dépend d'une clé Gemini valide et des modèles disponibles.
- Projet pensé pour un usage personnel : la configuration Firebase et la clé de signature sont celles du projet.

### Documentation

Les notes de conception, l'audit de l'application et les maquettes sont dans le dossier [`docs/`](docs). L'ancien descriptif du projet est dans [`docs/audit-application.md`](docs/audit-application.md).

### Crédits et licence

M3Finances est un dérivé d'[Expense Manager](https://github.com/nkuppan/expensemanager) de Naveen Kumar Kuppan, sous licence Apache 2.0. Il utilise Firebase et l'API Google Gemini.

Ce projet est distribué sous licence [Apache 2.0](LICENSE).

---

<a id="english"></a>

## English

M3Finances is an Android personal finance app, derived from [Expense Manager](https://github.com/nkuppan/expensemanager) by Naveen Kumar Kuppan. It is written in Kotlin with Jetpack Compose, Room and Koin, and adds money-tracking tools, an AI assistant and cloud backup.

### Features

**Everyday tracking**

- Accounts, including Mobile Money accounts, and income, expense or transfer transactions.
- Split transactions, custom categories and search.
- Monthly, weekly and daily budgets, with their equivalents, and envelopes.
- Analysis: balance, comparison with the previous month, trend.
- Transaction calendar.
- Amounts can be hidden on the home screen.

**Tools**

- Loans and debts in both directions, partial repayments and reminders.
- Savings goals.
- Installment payments, with completion forecasts against the deadline.
- Recurring and scheduled transactions, confirmed or postponed when due.
- Shopping list: ticking an item creates the transaction.
- Work time: converts a price into the hours of work it takes.
- Currency converter, using your free exchangerate-api.com key.
- PI-SPI aliases to copy and share, with a QR code.

**Artificial intelligence (Google Gemini, with your own key)**

- Financial chat assistant, by text or voice.
- Receipt analysis from a photo.
- Detection of Mobile Money payments (Wave, Orange Money, MTN MoMo, Moov Money, Djamo) in notifications, to be confirmed before saving.
- Category suggestion from a transaction's note.

**Data and notifications**

- Cloud backup (Firebase) with Google sign-in, and dated backups kept for 7 days.
- Restore from the cloud, from a specific day or from a file, and export.
- Daily summary, budget alerts at 80% and 100%, debt reminders.
- App lock, light and dark themes, shortcuts (new expense, debts, shopping).
- French and English.

### Installation

1. Open the [Releases](../../releases) page and download the latest `M3Finances-v<version>.apk`.
2. Install the APK, allowing installs from this source if Android asks.
3. For the assistant, receipt analysis and Mobile Money detection, save your Gemini key in the settings.
4. To detect payments, grant M3Finances notification access in Android's settings.
5. For backup, sign in with Google in the settings. The setup is described in [CLOUD_BACKUP_SETUP.md](CLOUD_BACKUP_SETUP.md).

**Android 8.0 or newer is required, on a 64-bit (arm64) device.**

The app asks for Internet and notification access, and the microphone only for the assistant's voice.

### Updates

Each version is numbered `1.4.<build>` and its internal number increases with every build. A new version installs over the previous one without uninstalling. The APK is signed with the repository's fixed key (`keys/debug.keystore`), so the signature stays the same from one version to the next.

### Building it yourself

Requirements: JDK 19 and the Android SDK (platform 36).

```bash
./gradlew assembleDebug             # debug APK
./gradlew testDebugUnitTest         # unit tests
```

The APK is produced in `app/build/outputs/apk/debug/`. The `VERSION_NAME` variable sets the version name.

Continuous integration (`.github/workflows/build.yml`) builds and tests every push, then publishes a numbered release with the APK for every push to `main`.

**Do not change the application identifier (`com.naveenapps.expensemanager`) or the signing key without updating Firebase.** Google sign-in and cloud backup depend on both.

### Known limitations

- Debug APK, without code shrinking, for 64-bit (arm64) devices only.
- Interface in French and English only.
- The assistant's free-form answers stay in French, whatever the app language.
- AI depends on a valid Gemini key and on the models being available.
- Designed for personal use: the Firebase configuration and signing key are the project's own.

### Documentation

Design notes, the application audit and mockups are in the [`docs/`](docs) folder. The former project description is in [`docs/audit-application.md`](docs/audit-application.md).

### Credits and license

M3Finances is derived from [Expense Manager](https://github.com/nkuppan/expensemanager) by Naveen Kumar Kuppan, under the Apache 2.0 license. It uses Firebase and the Google Gemini API.

This project is released under the [Apache 2.0](LICENSE) license.
