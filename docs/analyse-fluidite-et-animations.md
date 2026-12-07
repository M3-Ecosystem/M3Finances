# Analyse — fluidité à l'usage quotidien & manque d'animation

> **Statut** : audit statique du code (aucune modification apportée, aucun build lancé).
> **Date** : 27 novembre 2026 · branche `arena/908bf0af-m3finances` (base `f7ab28e`).
> **Décisions actées (27/11)** : (1) le verrou biométrique à chaque retour est voulu → il sort des
> défauts à corriger ; (2) direction visuelle = **motion expressive**, ce qui oriente les pistes B1–B8
> (voir §4 bis).
> **Périmètre lu** : `app/`, `core/*` (data, domain, database, designsystem), `feature/*` (dashboard,
> transaction, category, analysis, account, budget, filter), `macrobenchmark/`.

---

## 0. Comment lire ce document

Deux plaintes distinctes, traitées séparément :

| Partie | Question posée | Nature du problème |
|---|---|---|
| **A — Fluidité** | « l'app accroche / hésite / répond mal au quotidien » | travail inutile (CPU, I/O, réseau) et recompositions en trop |
| **B — Animation** | « l'app est sèche, rien ne bouge » | absence de motion system : transitions, listes, états, feedback |

Chaque constat suit le même format : **Constat → Preuve (fichier:ligne) → Effet perçu → Piste**.
Les pistes sont **des directions, pas des décisions** : rien n'est implémenté à ce stade.

**Limites de l'analyse, à assumer** : ce dépôt n'a ni cache Gradle ni accès réseau pour builder ici.
Tout ce qui suit vient de la lecture du code, pas de mesures Perfetto/JankStats sur appareil. Les
chiffres d'impact sont donc des **ordres de grandeur argumentés**, pas des mesures. Le §5 propose le
protocole pour les obtenir (le projet a déjà `macrobenchmark/`, il suffit de l'étendre).

---

## 1. Verdict en dix lignes

1. Le vrai problème n'est pas « Compose est lent », c'est **quatre écrans lourds composés en même
   temps au lancement**, chacun avec son ViewModel et sa propre requête sur les mêmes données.
2. Les mêmes données (toutes les transactions) sont **re-mappées et reformatées quatre fois** à
   chaque changement en base, alors que l'écran d'accueil n'en affiche que dix.
3. Il n'existe **aucun état de chargement** sur les écrans du quotidien : on voit « 0 FCFA » et
   « aucune transaction » avant que les vraies valeurs arrivent → effet de saccade et de données fausses.
4. Les listes du quotidien (transactions) ont des **clés instables et des groupes non virtualisés**,
   et **aucun retour tactile** (`indication = null`).
5. La recherche recompile une **regex par chaîne comparée**, à chaque frappe.
6. **72 `collectAsState()` et zéro `collectAsStateWithLifecycle`** : tout continue de travailler en
   arrière-plan et pendant les transitions.
7. Le démarrage fait du **réseau Firestore** et scanne des tables entières avant la première frame utile.
8. Côté animation : **zéro transition de navigation personnalisée** (on hérite du fondu par défaut du
   `NavHost`), **2 `animateItem()` sur 64 `LazyColumn`**, aucun montant animé, aucun passage animé
   entre vide/chargement/contenu, et **aucun fichier de tokens de motion**.
9. Le seul mouvement réussi — le `HorizontalPager` entre les quatre onglets — est une base solide à ne
   pas casser.
10. L'ordre efficace est : **fluidité « invisible » d'abord** (aucun changement de design), puis
    **motion system** sur les deux écrans héros (Accueil, Transactions), puis le reste.
11. La table `transaction` **n'a aucun index** (A12) : c'est le gain le plus « gratuit » du projet.
12. **Passer en Rust ne résout rien** (Partie C, §7) : le goulot est du travail redondant, pas la
    vitesse du code.

---

## 1 bis. Calibrage sur le volume réel (donnée du 27/11/2026)

**Appareil** : **639 transactions**, app utilisée depuis **3 mois** → ~213 par mois → **~7 transactions
par jour**. Au rythme actuel : **~2 560 à 12 mois**, **~5 100 à 24 mois**.

Ce chiffre ne change pas le diagnostic, mais il change **l'ordre** — et il corrige une intuition de la
première version de ce document (j'avais surestimé A4). Estimations d'ordre de grandeur, à confirmer
par le protocole du §5 :

| Constat | Coût aujourd'hui (639) | À 12 mois (~2 560) | Verdict |
|---|---|---|---|
| **A7** recherche (regex recompilée) | ~639 × 4,3 ≈ **2 750 compilations de regex par frappe** → **~40–80 ms** | ~11 000 → **150–300 ms** | **Le seul défaut déjà sensible aujourd'hui.** Correction = 3 lignes. **Monte en lot 1.** |
| **A2** quatre souscriptions au même flux | 4 × 639 objets + 4 requêtes Room par écriture → **~20–60 ms** | 100–250 ms | Pas encore bloquant, **le sera avant un an**. Lot 2 confirmé. |
| **A4** formatage de tout l'historique | 639 formats au lieu de 10 → **~2–4 ms** (`NumberFormat` est mis **en cache**, cf. `ApplicationNumberFormatter`) | 8–15 ms | **Correction honnête : ce n'est pas le coupable.** À corriger (1 ligne) mais **pas** à prioriser. Impact revu ★★. |
| **A5** groupes non virtualisés / clés instables | ~7 lignes par jour → ~1 groupe par jour | idem | C'est un défaut de **structure** (clés, ripple, feedback), pas de volume. Inchangé en lot 1. |
| **A10** dump cloud complet | 7 écritures/jour → **7 dumps complets par jour** de ~650 lignes | 7 dumps de ~2 600 lignes | À arbitrer (§4.3, question 3). |
| **A3** état de chargement | indépendant du volume | idem | Inchangé — reste un problème de **perception**. |

**Enseignement principal** : le volume n'est pas encore le goulot, mais **il double tous les 9 mois**.
Les trois corrections de fond (A7, A2, A4) sont toutes de coût **S** : les faire maintenant coûte le
même prix qu'aujourd'hui, et évite un mur à la deuxième année. Les deux autres défauts (A3, A5/B6)
n'ont rien à voir avec le volume : ils se ressentent **dès la première transaction**.

> **Note annexe — exactitude, pas performance.** `ApplicationNumberFormatter` partage des `NumberFormat`
> via `ConcurrentHashMap` (`NumberFormatRepositoryImpl.kt:135-160`), or `NumberFormat`/`DecimalFormat`
> ne sont **pas thread-safe**. Le formatage tourne sur `Dispatchers.computation` (plusieurs threads) et
> parfois sur le main. Il existe donc un risque — rare mais réel — de montant mal formaté. À traiter
> en même temps que A4 (`ThreadLocal` ou instance par thread).


---

## 0 bis. État d'avancement

Mise à jour au fil du travail. **Rien n'est committé ni poussé** sans accord explicite.

| Constat | État | Détail |
|---|---|---|
| **A7** — regex précompilée | ✅ **fait · compilé · tests OK** | `combiningDiacriticsRegex` hissée au niveau fichier dans `TransactionRepositoryImpl.kt` |
| **A1** — pager | ❌ **annulé (mesure terrain)** | `3 → 1` testé sur appareil : swipe **nettement pire**. Retour à `3`. Voir le constat mis à jour. |
| **B6** — feedback tactile | ✅ **fait** | Ripple rétabli sur les lignes de transaction ; *press-scale* 0.97 sur toutes les cartes cliquables (`AppCardView`) |
| A12 — index SQLite | ⏳ à faire (étape 2) | migration 25 → 26 + test instrumenté |
| A8 — cycle de vie | ⏳ à faire (étape 3) | 72 sites |
| A5 — clés / items | ⏳ à faire (étape 4) | prérequis des animations |
| A2, A3, A4, A9, A10 | ⏳ | A10 = conservé tel quel (décision 3) |
| **B8** — motion system | ✅ **fait · compilé** | `core/designsystem/motion/MotionTokens.kt` : durées, 3 courbes, 5 specs nommées |
| **B1** — transitions de navigation | ✅ **fait · compilé** | 4 specs branchées sur le `NavHost` : push 300 ms directionnel, pop miroir |
| B2 — `animateItem()` sur les listes | ⏳ **bloqué par A5** | sans clés stables, l'animation serait fausse |
| B3 — montants animés | ⏳ | nécessite de faire remonter les valeurs numériques (l'état ne porte que des chaînes formatées) |
| B4 — `AnimatedContent` chargement/vide/contenu | ⏳ **couplé à A3** | même chantier : sans `isLoading`, il n'y a que deux états |
| B5 — donut | ⏳ | une seule vue + animation de données |
| **B6 (press-scale)** | ✅ **fait · compilé** | `AppCardView` : 0.97 au press via `MotionSpecs.press`, appliqué en `graphicsLayer` (phase de dessin) — 44 cartes concernées |

> ✅ **Validé en CI** — runs [#46066124568](https://github.com/M3-Ecosystem/M3Finances/actions/runs/46066124568)
> (étape 1), [#46072351100](https://github.com/M3-Ecosystem/M3Finances/actions/runs/46072351100)
> (tokens + navigation) et [#46082785475](https://github.com/M3-Ecosystem/M3Finances/actions/runs/46082785475)
> (press-scale) : `debug-apk` ✓ et `unit-test` ✓ à chaque fois, artefact `app-debug-apk` (37 Mo).
> Ce qui reste non vérifié automatiquement : `spotlessCheck` n'est lancé par aucun workflow (à lancer à
> la main), et le ressenti du pager sur appareil.

---

# Partie A — Manque de fluidité à l'usage quotidien

## A1. Les quatre écrans principaux sont composés dès le démarrage

**Constat** — Le conteneur d'accueil est un `HorizontalPager` de 4 pages (Accueil, Analyse,
Transactions, Catégories). Il est configuré pour composer **toutes** les pages, y compris hors écran.

**Preuve**
- `app/.../ui/HomeScreen.kt:421-424` → `HorizontalPager(state = pagerState, …, beyondViewportPageCount = 3)`
- `app/.../ui/HomeScreenBottomBarItems.kt` → 4 entrées (`Home`, `Analysis`, `Transaction`, `Category`)
- Chaque page instancie son propre ViewModel : `DashboardScreen()`, `AnalysisScreen()`,
  `TransactionListScreen()`, `CategoryTransactionTabScreen()` (`HomeScreen.kt:425-445`), tous via
  `koinViewModel()`.

**Effet perçu** — Au lancement, l'app construit 4 `Scaffold` + 4 top bars + 3 FAB, 4 ViewModels,
~8 flux Room, un graphique Vico et une vue native MPAndroidChart — pour n'en afficher qu'un. Coût
concentré sur la première frame utile, plus de mémoire à maintenir. En contrepartie le swipe est
fluide ensuite : c'est vraisemblablement la raison de ce réglage (compromis assumé), mais il est
payé au pire moment.

**Piste initialement proposée** — `beyondViewportPageCount = 1`, en supposant que le coût de première
frame pesait plus lourd que la fluidité du geste.

**Résultat du test sur appareil (27/11) — PISTE INVALIDÉE.** Le swipe entre onglets est devenu
**nettement plus désagréable** qu'avec `3` : « pire qu'avant ». Le mécanisme est clair : avec `3`,
aucune composition ne se produit pendant le geste ; avec `1`, le pager doit composer et mesurer un
écran complet (ViewModel + souscriptions Room + `AndroidView` MPAndroidChart) **au milieu du swipe**.
La valeur d'origine n'était pas un oubli, c'était le prix assumé de la fluidité tactile.

**Ce que ça change pour la suite** — On ne touche plus à ce réglage tant que les pages ne sont pas
elles-mêmes bon marché à composer :
1. A2 (un seul flux partagé au lieu de 4) et A3 (pas de reconstruction depuis un état vide) réduisent
   le coût de composition d'une page ;
2. seulement ensuite, retenter `1` — et **valider avec `FrameTimingMetric`** (§5), pas au raisonnement.
   C'est exactement le genre de décision qu'une mesure tranche en 10 minutes et qu'un raisonnement
   tranche à l'envers.

---

## A2. Les mêmes données sont collectées quatre fois, sans partage

**Constat** — `GetTransactionWithFilterUseCase` est un **singleton** Koin, mais son `invoke()` renvoie
un **flux froid neuf** à chaque appel. Chaque appelant ouvre donc sa propre souscription Room et
re-mappe tout.

**Preuve**
- `core/domain/.../transaction/TransactionUseCaseModule.kt:62-69` → `single { GetTransactionWithFilterUseCase(...) }`
- `core/domain/.../transaction/GetTransactionWithFilterUseCase.kt` → `fun invoke(): Flow<...>` construit
  un `combine(...)` + `flatMapLatest { … }` neuf ; il fait en plus des `firstOrNull()` sur les
  repositories comptes/catégories **à chaque émission** (requêtes supplémentaires).
- Appelants au lancement : `DashboardViewModel.kt:89`, `DashboardViewModel.kt` via
  `GetTransactionGroupByCategoryUseCase` (`GetTransactionGroupByCategoryUseCase.kt:28`),
  `TransactionListViewModel.kt:45`, `CategoryTransactionListViewModel.kt:35`.

**Effet perçu** — À chaque écriture en base (ajout d'une transaction, mise à jour d'un solde de
compte, split items), **4 requêtes identiques** repartent et **4 mappings complets** sont recalculés,
dont 3 pour des écrans invisibles. C'est exactement le scénario « je saisis une dépense, l'accueil
rame une demi-seconde ».

**Piste** — Un seul flux partagé, exposé par un use case de type `GetTransactionUiItemsUseCase` avec
`stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())`, consommé par les 4 ViewModels
(singleton). Combiné à A1, on passe de 4 requêtes à 1.

---

## A3. Aucun état de chargement : « vide » et « pas encore arrivé » sont identiques

**Constat** — Les états initiaux valent zéro/`emptyList()`, et les écrans affichent immédiatement
l'état vide (ou 0 FCFA) faute de champ `isLoading`.

**Preuve**
- `DashboardState.kt` → aucun `isLoading`; l'état initial est construit avec
  `ExpenseFlowState()`, `transactions = emptyList()`, `Amount(0.0)` (`DashboardViewModel.kt:66-82`).
- `TransactionListState(emptyList())` (`TransactionListViewModel.kt:39-40`) et la branche
  `state.transactionListItem.isEmpty()` affiche `EmptyItem` (`TransactionListScreen.kt:184-193`).
- Seuls Budget et Calendrier ont un `isLoading` (`BudgetState.kt`, `CalendarState.kt`) ; le composant
  `LoadingItem` (`core/designsystem/.../components/EmptyItem.kt:87`) est un **spinner centré dans une
  boîte de 320 dp**, pas un squelette.

**Effet perçu** — Sur l'accueil : « 0 FCFA » puis, 1 à 3 frames plus tard, le vrai solde. Sur la
liste : « aucune transaction » qui clignote puis disparaît. L'utilisateur lit ces micro-états comme
des saccades et, pire, comme des données fausses. Sur un téléphone d'entrée/milieu de gamme, ce
n'est pas 2 frames mais 100–300 ms.

**Piste** — Ajouter un `isLoading` (ou un `UiState<T>` comme le fait déjà `CategoryTransactionListViewModel`)
et distinguer visuellement : squelette (ou valeurs « — ») → contenu, avec `AnimatedContent`. Ne jamais
afficher `EmptyItem` avant la première émission.

---

## A4. On formate toutes les transactions… pour n'en garder dix

**Constat** — Le dashboard convertit et formate **l'intégralité** des transactions du filtre courant,
puis fait `.take(10)`.

**Preuve** — `DashboardViewModel.kt:96-104` :
`transactions?.map { it.toTransactionUIModel(getFormattedAmountUseCase.invoke(...)) } ?: emptyList()).take(MAX_TRANSACTIONS_IN_LIST)`
avec `MAX_TRANSACTIONS_IN_LIST = 10` (`:408`).

**Effet perçu** — Le coût est proportionnel à **l'historique complet**, pas à ce qui est visible.
`toTransactionUIModel` + `getFormattedAmountUseCase` (chaîne `NumberFormat`/`DecimalFormat`, cf.
`CurrencyRepositoryImpl.kt:52` + `NumberFormatRepositoryImpl.getFormatter()`) par ligne. Après deux ans
d'usage (2 000–5 000 lignes), c'est un travail de plusieurs dizaines de millisecondes refait à chaque
émission, sur `Dispatchers.computation` — donc en concurrence directe avec le thread de composition.

**Piste** — `take(10)` **avant** le `map` (ou `LIMIT` côté SQL), et un cache LRU `(montant, devise) →
montant formaté` pour éviter de reformater les mêmes valeurs (les montants se répètent massivement :
loyers, abonnements, transports).

---

## A5. Lignes de transaction : pas de feedback tactile, clés instables, groupes non virtualisés

**Constat** — Trois défauts dans la zone la plus utilisée de l'app.

**Preuve**
- `feature/transaction/.../list/TransactionItem.kt:170` → `indication = null` dans le
  `combinedClickable` : **aucun ripple**. C'est le seul retour tactile attendu sur Android pour dire
  « ton tap est reçu ».
- `TransactionListScreen.kt:195` → `val sections = buildSections(state.transactionListItem)` est appelé
  **en pleine composition** (dans le `LazyListScope`), donc ré-exécuté à chaque recomposition de la
  liste (à chaque tap de sélection, par exemple).
- `TransactionListScreen.kt:210` → `item(key = "group_$sectionIndex")` : clé **basée sur l'index**.
- `TransactionGroupCard` (`:262-330`) rend **toutes** les transactions d'une journée dans un `Column` :
  un seul item de liste. Une journée à 25 lignes = 25 lignes composées d'un bloc, sans recyclage.
- `selectedTransactions: Set<String>` est passé à chaque groupe : **un** tap recompose **tous** les
  groupes visibles.

**Effet perçu** — La sélection multiple saccade ; le scroll est plus coûteux qu'il ne devrait ;
impossible d'animer correctement (une clé index n'a pas d'identité, donc pas d'animation d'insertion /
suppression / déplacement fiable). Et sans ripple, l'app paraît « en retard » même quand elle répond.

**Piste** — Un item de liste **par transaction** (header / ligne / divider en `contentType`), clé =
`item.id`, `buildSections` en `remember(state.transactionListItem)`, `derivedStateOf` pour l'ensemble
sélectionné, et `Modifier.animateItem()` (voir B2).

---

## A6. Coût par ligne : `resources.getIdentifier` + `Color.parseColor` en recomposition

**Constat** — Les icônes sont résolues **par nom** à chaque rendu de ligne.

**Preuve** — `core/designsystem/.../ui/extensions/ContextExt.kt:10` :
`this.resources.getIdentifier(iconName, "drawable", packageName)`. Le helper `getDrawable` est utilisé
12 fois (TransactionItem, AccountSubtitle, TransferAccountsRow, SelectAccount/Category…). S'y ajoutent
`getColorValue()` → `Color.parseColor(...)` (`ui/utils/CommonStyles`/`UtilExt`) et `Color(int)`.

**Effet perçu** — `getIdentifier` est une résolution texte→id par table de ressources : coûteuse et
non mise en cache par le système. Pendant un fling de 60 fps, chaque ligne visible la paie, souvent
plusieurs fois (recomposition partielle). Cumulé à `animateFloatAsState` + `animateContentSize` par
ligne (`TransactionItem.kt:98` et `:176`), chaque ligne porte son propre travail d'animation.

**Piste** — `remember(iconName) { context.getDrawable(iconName) }` en attendant mieux, ou une
`Map<String, Int>` construite une fois au démarrage depuis la liste des drawables connus. Idem pour
les couleurs : cache `String → Color`.

---

## A7. Recherche : une regex compilée par chaîne comparée

**Constat** — La normalisation accent-insensible compile un `Regex` **à chaque appel**, et elle est
appelée plusieurs fois par transaction.

**Preuve** — `core/data/.../TransactionRepositoryImpl.kt:48-52` :
```kotlin
Normalizer.normalize(text, Normalizer.Form.NFD)
    .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
    .lowercase()
```
Utilisée dans `matchesSearch` sur `notes`, `category.name`, `fromAccount.name`, `toAccount.name` et
**chaque** split item → ~5 normalisations par transaction, donc ~5 compilations de regex par
transaction **et par frappe** (le `debounce(300)` de `TransactionSearchViewModel` limite la casse mais
ne l'élimine pas). En plus, `searchTransactions` charge la table entière puis filtre en Kotlin
(`:47-53`), avec un `sortedByDescending` supplémentaire.

**Effet perçu** — La recherche « accroche » quelques centaines de millisecondes sur gros historique,
et le clavier semble sauter pendant la frappe.

**Piste** — `private val diacritics = "\\p{M}+".toRegex()` en constante de fichier (ou un
`Pattern` précompilé) ; à terme, `LIKE`/`FTS4` SQL si l'historique devient gros.

---

## A8. Cycle de vie : rien ne s'arrête jamais

**Constat** — Toute la couche UI collecte sans conscience du cycle de vie, et aucun ViewModel ne
partage son flux.

**Preuve (mesuré sur le repo)** —
- `collectAsState()` : **72 occurrences**
- `collectAsStateWithLifecycle` : **0**
- `stateIn(` : **0** · `SharingStarted` : **0**

**Effet perçu** — App en arrière-plan ou écran quitté : les ViewModels continuent de mapper,
formater et émettre ; Room continue de pousser. Au retour au premier plan, il y a une file de
changements à digérer **au moment précis** où l'utilisateur veut interagir. C'est le « ça saccade
quand je reviens sur l'app ».

**Piste** — Passage mécanique à `collectAsStateWithLifecycle()` (une ligne par site) + `stateIn(...,
WhileSubscribed(5_000), …)` dans les ViewModels. Gain élevé, risque quasi nul, aucune décision de
design.

---

## A9. Démarrage : du réseau et des scans de tables avant la première frame utile

**Constat** — Le travail de démarrage est lourd et partiellement réseau.

**Preuve**
- `app/.../initializer/AppInitializer.kt:45` : `CoroutineScope(SupervisorJob() + Dispatchers.Main).launch { … }`
  puis **12 résolutions Koin** (`GlobalContext.get().get()`) dans `create()`, c'est-à-dire pendant
  `InitializationProvider`, sur le thread principal.
- `:118-126` → `reconcileExistingLocalDatabase()` : `trySilentSignIn()` puis `syncAll()` **à chaque
  démarrage à froid** quand la base existe.
- `CloudBackupRepositoryImpl.cloudLastSyncedAtMillis()` → **aller-retour Firestore** avant de savoir
  s'il faut synchroniser.
- `hasLocalModifications()` → lit **toutes** les lignes de `account`, `transaction`, `shopping_list`,
  `pi_spi_alias` quand `lastLocalSyncedAt == 0`.
- `MainActivity.kt:60` : `installSplashScreen()` **sans** `keepOnScreenCondition` → le splash
  disparaît dès la première frame, même si le contenu n'est pas prêt (cf. A3 + B7).
- `MainActivity.kt:67` et `:77` : deux `enqueueUniquePeriodicWork` dans `onCreate`.
- `MainActivity.kt:113` : `launchAppUpdateCheck()` à **chaque** `onStart` (appel au service Play Core
  à chaque retour au premier plan).
- `HomeScreen.kt:306-314` : demande de `POST_NOTIFICATIONS` dès la première composition de l'accueil.
- `MainViewModel.kt:21-28` : thème initialisé sur `MODE_NIGHT_FOLLOW_SYSTEM`, puis DataStore émet la
  vraie valeur → **flash de couleurs** au démarrage si l'utilisateur a choisi un thème explicite.

**Effet perçu** — Démarrage à froid plus long qu'il ne devrait, écran qui se repeint, et un dialogue
système (permission) à la figure dès la première ouverture. Chaque retour dans l'app déclenche un
appel Play + (si activé) le verrou biométrique (`onStop` → `lockApp()`, `MainActivity.kt:116-119`).

**Piste** — Décaler la réconciliation cloud **après la première frame** (et ne pas la refaire si un
sync a eu lieu il y a < X minutes) ; vérifier `getCurrentUserId()` en local avant tout appel réseau ;
demander `POST_NOTIFICATIONS` au moment où l'utilisateur active un rappel, pas au lancement ; limiter
le check Play à une fois par jour ; charger le thème avant `setContent` (ou garder le splash).

---

## A10. Sauvegarde cloud complète, 10 s après chaque édition

**Constat** — Chaque invalidation de n'importe quelle table planifie un dump **complet** de la base
vers Firestore.

**Preuve** — `core/data/.../cloudbackup/DatabaseChangeCloudBackupTrigger.kt:22-61` (observer sur 18
tables → `markLocalChanged()` + `scheduleDebouncedBackup()`),
`CloudBackupScheduler.kt` (`DEBOUNCE_DELAY_SECONDS = 10`, `ExistingWorkPolicy.REPLACE`),
`CloudBackupRepositoryImpl.syncAllInternal()` (`:190` et suivantes : relit comptes, catégories,
transactions, splits, budgets, dettes, objectifs, listes… et compare document par document).

**Effet perçu** — Saisir trois dépenses d'affilée déclenche, ~10 s après la dernière, un dump complet
en concurrence CPU/réseau avec le scroll de l'accueil qui vient de se mettre à jour. Sur un gros
historique, c'est perceptible.

**Piste** — Au minimum : ne pas planifier le worker quand l'app est au premier plan (pousser au
passage en arrière-plan), ajouter une contrainte de charge, et à terme passer à un envoi
**incrémental** (les `localRows` sont déjà lues entièrement, la comparaison doc par doc coûte plus
cher que l'upload).

> **DÉCISION 27/11 — conservé tel quel.** Le comportement (dump complet 10 s après chaque modification)
> ne change pas. Conséquence assumée : ~7 sauvegardes complètes par jour. Point de vigilance noté pour
> dans un an : à ~2 600 lignes, chaque dump pèse 4× plus qu'aujourd'hui. Ce n'est **pas** un chantier,
> juste une ligne sur le tableau de bord à surveiller via la mesure `MemoryUsageMetric` (§5).

---

## A11. Frictions du quotidien qui ne sont pas du « jank » mais qui se ressentent

Ce sont des choix de produit, listés pour être **décidés**, pas corrigés à l'aveugle :

| Friction | Preuve | Statut / question |
|---|---|---|
| Verrou biométrique à **chaque** retour dans l'app (`onStop`) | `MainActivity.kt:116-119`, `:133+` | **ACTÉ : voulu tel quel.** On ne le supprime pas. Seule piste restante, purement cosmétique : que l'apparition de l'écran de verrouillage soit une transition douce (fondu 150 ms) plutôt qu'un remplacement sec — ça ne change pas la sécurité, juste la perception. |
| Dialogue « Épargner ce montant ? » **après chaque revenu** | `TransactionCreateViewModel` (`suggestContributionUseCase`), `TransactionCreateScreen.kt:157-183` | Interrompt le geste « saisir → valider ». Un bandeau non bloquant serait plus fluide. |
| Demande d'avis Play après N transactions | `TransactionCreateViewModel.onNewTransactionCreated()` | Peut s'afficher juste après une saisie : mauvais moment. |
| Suggestion de catégorie par **IA réseau** après 1 s de frappe | `TransactionCreateViewModel.setNotes()` (`delay(1000)` + `suggestCategoryUseCase`) | La catégorie peut changer sous le doigt. Garder le local, mettre l'IA derrière une action explicite. |

---

## A12. Aucun index sur la table `transaction` (le levier le plus « gratuit » du projet)

**Constat** — La table la plus grosse et la plus interrogée de l'app n'a **aucun index** :
ni sur `created_on` (le tri et le filtre de période), ni sur les clés étrangères.

**Preuve**
- `core/database/.../entity/TransactionEntity.kt` → `@Entity(tableName = "transaction", foreignKeys = […])`
  **sans** paramètre `indices`. À comparer avec `EnvelopeEntity.kt:26` (`Index(["category_id"])`),
  `PendingTransactionEntity.kt:13-16` (3 index) et `PiSpiAliasEntity.kt:10` (`Index(["institution_id"])`).
- `core/database/.../entity/TransactionSplitItemEntity.kt` → pas d'index sur `transaction_id` non plus.
- `DatabaseMigrations.kt` → les seuls index créés par migration sont `index_envelope_category_id`
  (`:320`), les index `pending_transaction_*` (`:341`) et `index_pi_spi_alias_institution_id` (`:431`).
- Requêtes concernées (`TransactionDao.kt:52-80`) :
  ```sql
  WHERE (from_account_id IN(:accounts) OR to_account_id IN(:accounts))
    AND (category_id IN(:categories) OR EXISTS (
          SELECT 1 FROM transaction_split_item WHERE transaction_id = transaction.id …))
    AND type IN(:transactionTypes)
    AND created_on BETWEEN :fromDate AND :toDate
  ORDER BY created_on DESC
  ```

**Effet perçu** — Chaque requête filtrée = **scan complet de la table** + **tri temporaire** (le
`ORDER BY created_on DESC` ne peut pas s'appuyer sur un index). Le sous-`EXISTS` corrélé sur
`transaction_split_item` est, au pire, quadratique ; SQLite peut fabriquer un index transitoire
automatique, mais il le **reconstruit à chaque requête**. Et comme 4 souscriptions tournent en même
temps (A2), ça fait 4 scans + 4 tris par écriture. À 639 lignes c'est encore court ; à 2 560, c'est
la première chose qui lâchera.

**Piste** — `version = 26` + `MIGRATION_25_26` (les migrations sont écrites à la main dans
`DatabaseMigrations.kt`, validées par un test instrumenté `Migration25To26Test`) :
- `CREATE INDEX index_transaction_created_on ON transaction (created_on)` — sert le `BETWEEN` **et** le
  `ORDER BY` ;
- `CREATE INDEX index_transaction_category_id` / `index_transaction_from_account_id` /
  `index_transaction_to_account_id` — servent le filtre et suppriment les avertissements Room sur les FK ;
- `CREATE INDEX index_transaction_split_item_transaction_id` — sert le `EXISTS` et le chargement des
  splits par `@Relation`.

Coût : une migration + un test. Gain : les requêtes passent de O(n) à O(log n) **sans toucher une ligne
d'UI**. C'est le meilleur rapport gain/risque de tout le document.

---

# Partie B — Manque d'animation

## B0. Ce qui existe déjà (à préserver)

Pour ne pas jeter ce qui marche :

| Élément | Où | Qualité |
|---|---|---|
| Pager d'onglets animé + bottom bar | `HomeScreen.kt:421` + `NavigationBarItem` | **Bon** : mouvement directionnel, cohérent avec le geste |
| Champs conditionnels dans les formulaires | `AnimatedVisibility` ×30, surtout dans `feature/*/create/*` | Bon usage, à garder |
| Sélecteur de couleur / icône | `ColorSelectionScreen.kt:230,273`, `IconSelectionScreen.kt` | Animations de sélection soignées |
| Donut des catégories | `PieChartView.kt` (`animateY(900)`) | Bonne intention, mais mal câblée (cf. B5) |
| Bandeau permission notification | `HomeScreen.kt:389-394` | `fadeIn + expandVertically + scaleIn` : exactement le bon pattern |

Le problème n'est donc pas l'absence de savoir-faire : c'est que ces patterns sont **concentrés dans
les formulaires de création** et **absents des surfaces qu'on regarde tous les jours**.

## B1. Aucune transition de navigation

**Constat** — Le `NavHost` n'a **aucune** transition personnalisée : chaque navigation utilise le
fondu par défaut.

**Preuve** — `grep "enterTransition|exitTransition|popEnterTransition"` sur tout le repo → **0 résultat**.
`HomePageNavHostContainer` (`HomeScreen.kt:125-134`) déclare ~40 `composable<...>` sans aucune spec.

**Effet perçu** — Un fondu (700 ms par défaut dans les versions récentes de Navigation Compose — à
confirmer avec la version réellement résolue par le BOM `2026.02.00`) est perçu comme **lent et sans
direction** : on ne sait pas si on est entré « dedans » ou si l'écran a simplement remplacé l'autre.
C'est le facteur n°1 de la sensation « ça manque d'animation », avant même les listes.

**Piste** — Spécifier selon la nature de l'écran, pas au hasard :
- **détail / création** (push) → glissement horizontal + fondu, 300 ms, easing standard ;
- **modales et sous-écrans de réglages** → `fadeThrough` court (150–200 ms) ;
- **retour** → miroir exact du push (sinon on « sent » l'incohérence) ;
- les 4 onglets du pager restent **sans** transition de navigation (le geste gère).

## B2. Les listes ne bougent pas

**Constat** — Aucune animation d'élément dans les listes du quotidien.

**Preuve** — `Modifier.animateItem()` : **2 occurrences** seulement, sur **64 `LazyColumn`** du repo —
`AccountListScreen.kt:210` et `CategoryListScreen.kt:227`. Rien sur les transactions, le dashboard, les
budgets, les dettes, les objectifs, les listes de courses. Aucun `contentType` (0 occurrence).

**Effet perçu** — Ajouter une dépense : elle apparaît d'un coup, la liste se décale d'un coup. Supprimer :
disparition instantanée, et la ligne suivante « téléporte » l'information. C'est le geste le plus
fréquent de l'app et c'est le plus sec.

**Piste** — `Modifier.animateItem(fadeInSpec, placementSpec = spring(...), fadeOutSpec)` sur les listes
de transactions / budgets / dettes / objectifs, **après** A5 (sans clé stable, l'animation sera fausse).

## B3. Les montants ne sont jamais animés

**Constat** — Aucune animation numérique : `animateIntAsState` = **0**, `animateFloatAsState` = 11
(dont le swipe des lignes), aucun compteur.

**Effet perçu** — Le solde passe de 164 895 à 152 395 FCFA sans transition. Dans une app de finances,
c'est **le** chiffre qui mérite un mouvement : c'est là que l'utilisateur regarde.

**Piste** — Compteur animé (valeur animée + formatage à chaque frame) **uniquement** sur le héros de
l'accueil, le total de période et le donut. En expressif : ressort avec léger overshoot (le montant
dépasse de ~2 % puis revient). Jamais sur chaque ligne de liste (coût + bruit visuel).

## B4. Aucun passage animé entre chargement / vide / contenu

**Constat** — `AnimatedContent` : **1 seul usage** dans tout le repo (`CategoryListScreen.kt:167`).
Les bascules `EmptyItem ↔ contenu` sont des `if/else` secs.

**Preuve** — `TransactionListScreen.kt:184-193` (vide) vs `:194-260` (contenu) ; `DashboardScreen.kt`
(états séparés : budgets vides, transactions vides, etc.).

**Effet perçu** — Combiné à A3, on obtient un « clignotement » : vide → contenu sans fondu. L'œil lit ça
comme un défaut d'affichage.

**Piste** — `AnimatedContent` (ou `Crossfade` court) entre états, **en même temps** que l'ajout du
`isLoading` : c'est le même chantier, autant le faire une fois.

## B5. Graphiques : une animation bien intentionnée mais mal câblée

**Constat** — `PieChartView` enveloppe une vue Android native dans un `Crossfade(targetState = chartData)`,
et relance donc la création d'un `AndroidView` MPAndroidChart **à chaque changement de données**.

**Preuve** — `core/designsystem/.../ui/components/PieChartView.kt:56-118` :
`Crossfade(targetState = chartData)` (`:56`) → `AndroidView(factory = { PieChart(context)… })` (`:57`), avec
`animateY(900, Easing.EaseInOutCubic)` protégé par un `isAnimated` (`:105-107`). Côté Vico
(`NetWorthGraphView.kt`, `AnalysisGraphScreen.kt`), aucune animation de données n'est explicitement
configurée.

**Effet perçu** — Au premier affichage : joli balayage. Ensuite, chaque changement de filtre de période
recrée une vue native (mesure + layout + parsing des entrées) et anime l'**opacité** entre deux donuts,
pas la donnée. Sur un appareil modeste, c'est un à-coup à chaque changement de période.

**Piste** — Une seule vue conservée (`update` au lieu d'un nouveau `factory`), animation de mise à jour
des valeurs, et crossfade très court (150 ms) réservé aux changements de catégorie ; vérifier/activer
les animations de données Vico.

## B6. Micro-interactions : absence de feedback

**Constat** — Le retour tactile de base est désactivé sur la ligne la plus utilisée, et les cartes
n'ont aucun état pressé.

**Preuve** — `TransactionItem.kt:170` (`indication = null`) ; `AppCardView` (`OutlinedCard(onClick)`
→ ripple Material par défaut, aucun `pressed` scale) ; pas de `graphicsLayer` de pression (11 usages de
`graphicsLayer`, tous pour translation/alpha).

**Effet perçu** — Une app « sourde » : on tape, rien ne confirme, on retape. C'est aussi une cause
directe de « manque de fluidité » ressentie — la latence perçue dépend du feedback, pas seulement des ms.

**Piste** — Rétablir le ripple par défaut (une ligne), puis `scale 0.96` au press avec ressort
`expressiveBouncy` (`dampingRatio ≈ 0.6`) sur les cartes cliquables, les tuiles de catégorie et les
boutons de la barre d'onglets. Faible coût, effet immédiat — c'est la brique expressive la plus
rentable de tout le document.

## B7. Splash et démarrage : deux transitions au lieu d'une

**Constat** — Le splash système est installé sans condition de maintien.

**Preuve** — `MainActivity.kt:60` : `installSplashScreen()` sans `setKeepOnScreenCondition`.

**Effet perçu** — Splash → écran vide → contenu qui se remplit (cf. A3). Trois états visuels pour une
seule arrivée.

**Piste** — Garder le splash jusqu'à ce que le premier état réel du dashboard soit disponible
(condition sur un `StateFlow`), puis laisser A3/B4 faire le fondu vers le contenu.

## B8. Aucun « motion system »

**Constat** — Les durées et les easings sont écrits à la main, partout, avec des valeurs différentes.

**Preuve** — `tween(` : **50 occurrences**, `spring(` : **4**, aucune constante partagée, aucun fichier
de tokens ; `core/designsystem/` n'a pas de dossier `motion/`.

**Effet perçu** — Quand il y a des animations, elles ne « dansent » pas ensemble : durées incohérentes,
easings différents d'un écran à l'autre. C'est ce qui distingue une app « avec des animations » d'une
app qui *respire*.

**Piste** — Un fichier `core/designsystem/.../motion/MotionTokens.kt` portant la direction
**expressive** retenue : des **ressorts nommés** plutôt que des durées arbitraires
(`expressiveFast`, `expressiveSmooth`, `expressiveBouncy`), des easings `Emphasized*`, et des specs
prêtes à l'emploi (`placeSpec`, `resizeSpec`, `fadeThroughSpec`, `pressSpec`). Puis remplacer les
`tween(...)` dispersés au fur et à mesure — pas d'un coup.

**Garde-fou propre à l'expressif** : un ressort sur un **placement de liste** est délicieux ; un
ressort sur une **transition d'écran** donne le mal de mer. Le §4 bis fixe la frontière.

## B9. Ce qui manque encore, mais plus tard (et sous conditions)

- **`SharedTransitionLayout`** (container transform carte → détail) : très joli, mais coûteux et encore
  expérimental ; à n'envisager qu'**après** A1–A5, sinon on anime des transitions qui saccadent.
- **Predictive back** (Android 14+) : gratuit en cohérence, mais demande de revoir les `BackHandler`
  (dont celui du pager, `HomeScreen.kt:316-325`).
- **Animations de graphes à l'entrée du dashboard** : sympa, mais ne pas animer un écran qui compose
  déjà 4 pages (A1).

---

## 2. Priorisation

Notation : **Impact** = ressenti quotidien · **Coût** = effort dev · **Risque** = régression possible.

| # | Chantier | Impact | Coût | Risque | Lot |
|---|---|---|---|---|---|
| A1 | `beyondViewportPageCount = 0/1` | ★★★ | XS | Faible | 1 |
| A8 | `collectAsStateWithLifecycle` + `stateIn` | ★★★ | S | Faible | 1 |
| A4 | `take(10)` avant `map` (+ `NumberFormat` thread-safe) | ★★ | S | Faible | 1 (rapide) |
| A5 | Clés stables, un item par transaction, `remember(buildSections)` | ★★★ | M | Moyen | 1 |
| A3 | `isLoading` + squelette (Accueil, Transactions) | ★★★ | M | Faible | 1 |
| A6 | Cache des ids de drawables / couleurs | ★★ | S | Faible | 1 |
| B6 | Ripple + press-scale | ★★★ | XS | Nul | 1 |
| **A12** | **Index SQLite sur `transaction` (+ splits)** | ★★★ | S | Faible (migration testée) | 2 |
| A2 | Flux transactions partagé (1 requête au lieu de 4) | ★★★ | M | Moyen | 2 |
| A9 | Démarrage : cloud différé, permission au bon moment, thème avant `setContent` | ★★★ | M | Moyen | 2 |
| B1 | Transitions de navigation (push/pop/modale) | ★★★ | S | Faible | 2 |
| B8 | Tokens de motion | ★★ | S | Nul | 2 |
| B2 | `animateItem()` sur les listes principales | ★★ | S | Faible | 3 |
| A7 | Regex précompilée (recherche) | ★★★ | XS | Faible | **1** (mesuré sensible dès 639) |
| B3 | Montants animés (héros + totaux) | ★★ | S | Faible | 3 |
| B4 | `AnimatedContent` chargement/vide/contenu | ★★ | S | Faible | 3 |
| A10 | Sync cloud hors premier plan / incrémentale | ★★ | M | Moyen | **assumé — conservé tel quel** |
| B5 | Donut : une vue, animation de données | ★ | M | Faible | 4 |
| B9 | Shared transitions, predictive back | ★ | L | Moyen | plus tard |
| A11 | Arbitrages produit (dialogues, avis Play, IA) | ★★★ | — | — | **décision** (verrou = acté) |

**Logique des lots**
- **Lot 1 — « la fluidité qu'on ne voit pas »** : aucun changement visuel, uniquement du travail
  supprimé. C'est le meilleur rapport effet/risque, et ça rend le lot 2 crédible. **A7 y entre** : sur
  639 transactions, la frappe dans la recherche coûte déjà 40–80 ms de regex par caractère — c'est le
  seul point du document qui s'entend *aujourd'hui*.
- **Lot 2 — démarrage + motion de navigation** : ce sont les deux moments où l'utilisateur juge l'app
  (« ça met combien de temps », « ça répond quand je tape un écran »). En **expressif**, la navigation
  reste directionnelle et courte : c'est sur les composants, pas sur les écrans, que le ressort se voit.
- **Lot 3 — le mouvement au quotidien** : listes, montants, états. À faire **après** A5, sinon les
  animations seront posées sur des clés instables.
- **Lot 4 — le raffinement** : à ne pas commencer avant que les mesures du §5 montrent des frames
  propres.

---

## 3. Ce qu'il ne faut pas faire

- **Ne pas animer pour compenser la lenteur.** Un `animateItem` par-dessus une liste non virtualisée
  rend les choses **pires** (plus de frames à peindre). Ordre : supprimer le travail, puis animer.
- **Ne pas animer pendant le scroll** au-delà de l'`animateItem` de placement (pas de scale/alpha
  pilotés par la position de scroll sur chaque ligne : c'est le piège classique).
- **Ne pas allonger les transitions de navigation** (déjà trop longues par défaut). Objectif : 250–300 ms,
  jamais 500.
- **Ne pas animer les montants de chaque ligne de liste** : un seul compteur animé, sur le héros.
- **Ne pas mettre de ressort sur les transitions d'écran** : c'est le seul endroit où l'expressif doit
  rester linéaire/décéléré (cf. §4.2). Le rebond se joue dans les composants.
- **Ne pas multiplier les specs de ressort** : trois specs nommées suffisent. Trente valeurs = app
  incohérente, même si chaque animation prise isolément est jolie.
- **Ne pas casser le pager** : c'est le mouvement le plus réussi de l'app.
- **Ne pas ajouter de dépendance d'animation** (Lottie est déjà là, inutile pour ce besoin).

---

## 4. Décisions

### 4.1 Actées

| # | Décision | Conséquence sur ce document |
|---|---|---|
| 1 | **Verrou biométrique à chaque retour : voulu tel quel** | Sorti des défauts. Seule amélioration autorisée : fondu de 150 ms vers l'écran de verrouillage (aucun impact sécurité). Aucune piste de « délai de grâce ». |
| 2 | **Direction visuelle : expressive** | Les pistes B1–B8 sont recalibrées en conséquence (§4.2) : ressorts nommés, easings `Emphasized`, scale au press, compteur à ressort. La sobriété n'est plus l'objectif ; la **cohérence** le devient. |
| 3 | **Sauvegarde cloud : conservée telle quelle** (dump complet, 10 s après chaque modification) | A10 sort du plan d'action. Seul reste un point de vigilance de mesure à 12 mois (volume ×4). |
| 4 | **Dialogue d'épargne → option B : bandeau non bloquant** | L'écran de création se ferme normalement ; la suggestion devient une carte animée dans le shell principal. Esquisse technique en §4.5. |

### 4.2 Ce que « expressive » change concrètement

L'expressif ne veut pas dire « partout » : il veut dire « franc là où l'utilisateur agit ». Frontière
proposée, à valider en la lisant :

| Surface | Traitement | Pourquoi |
|---|---|---|
| Navigation push/pop (détail, création) | glissement + fondu, **280–320 ms**, easing `EmphasizedDecelerate` | Un ressort ici = mal de mer. L'expressif se joue dans la **vitesse** et la **direction**, pas dans le rebond. |
| Modales, bottom sheets, dialogues | `fadeThrough` 150–200 ms + scale 0.96→1 | Doit rester rapide : ce sont des interruptions. |
| Cartes, boutons, tuiles de catégorie | `scale 0.96` au press, ressort `dampingRatio ≈ 0.6` | C'est **là** que le rebond est agréable : l'objet répond au doigt. |
| Listes (`animateItem`) | placement en ressort `dampingRatio 0.75–0.85`, `stiffness 380` | Rebond visible mais pas clownesque ; au-delà de 0.5, la liste « tremble ». |
| Montant héros du dashboard | compteur à ressort + léger overshoot (1.02 puis retour) | Le chiffre « arrive », il ne s'affiche pas. |
| Navigation d'onglets (pager) | **inchangée** | Déjà expressive par le geste. Ne pas doubler. |
| Écrans de paramètres / listes longues | fondu simple | Personne ne regarde une animation de réglage. |

**Règle de cohérence** : une seule famille de ressorts (`expressiveFast`, `expressiveSmooth`,
`expressiveBouncy`) définie dans `MotionTokens.kt`, utilisée partout. Trois ressorts nommés valent
mieux que trente valeurs au hasard.

### 4.3 Encore ouvertes

1. ~~Dialogue d'épargne~~ → **tranché : option B (bandeau non bloquant)**, cf. §4.1 et §4.5.
2. ~~Volume réel de l'historique~~ → **renseigné : 639 transactions en 3 mois** (§1 bis). Conséquence
   déjà appliquée : A7 passe en lot 1, A4 est réévalué à la baisse.
3. ~~Sauvegarde cloud~~ → **conservée telle quelle** (décision 3, §4.1).
4. **Avis Play et suggestion IA de catégorie** : les garder tels quels, ou les déplacer hors du geste
   de saisie ?

### 4.4 Le dialogue d'épargne, expliqué

**Comportement actuel** (`TransactionCreateViewModel.kt:452-462`, `TransactionCreateScreen.kt:157-183`) :
on enregistre un **revenu** ; si au moins un objectif d'épargne est en stratégie « % du revenu », l'écran
de création **ne se ferme pas** et un `AlertDialog` demande « Épargner ce montant ? » avec « Oui,
transférer » / « Non merci ». La transaction **est déjà enregistrée** à cet instant, mais l'utilisateur
ne peut sortir qu'en répondant. C'est ce qu'on appelle « bloquant ».

| Option | Ce que voit l'utilisateur | Avantage | Inconvénient |
|---|---|---|---|
| **A — Bloquant** (actuel) | Dialogue avant de pouvoir sortir | Impossible à rater ; l'épargne se fait | Casse le geste saisir → valider ; impression que la saisie n'est pas terminée ; N dialogues pour N encaissements |
| **B — Bandeau ✅ retenu** | L'écran se ferme ; une carte apparaît sur l'accueil : « 1 500 FCFA reçus — épargner 10 % pour *Projet* ? [Oui] [Plus tard] » | Fluidité totale, feedback immédiat | Facile à ignorer → moins d'épargne effective |
| **C — Hybride** | Bandeau par défaut ; dialogue seulement au-dessus d'un seuil (ex. 10 000 FCFA) ou à la première fois | Compromis | Un peu plus de logique |

**Recommandation** (compte tenu du volume : ~7 saisies/jour, et de la plainte n°1 = fluidité) : **B ou C**.
Le geste de saisie redevient ininterrompu ; la suggestion d'épargne devient une information, pas un péage.
**A** reste cohérent si l'épargne est l'objectif central du produit — c'est un choix de produit, pas un
choix technique.

### 4.5 Option B — ce qu'elle implique techniquement (esquisse, non implémentée)

Le point délicat n'est pas le bandeau : c'est que **la suggestion doit survivre à la fermeture de
l'écran de création**. Aujourd'hui elle vit dans `TransactionCreateState`, qui meurt avec l'écran.
Pour un bandeau affiché après `closePage()`, il faut la sortir de là.

| Élément | Rôle | Où |
|---|---|---|
| **Porteur de suggestion en mémoire** | `StateFlow<SuggestionEnAttente?>`, écrit avant `closePage()`, lu par le shell. Singleton Koin. Pas de persistance : perdu au kill du process, ce qui est acceptable (une suggestion d'épargne non vue n'est pas une donnée critique). | nouveau, `core/domain` (ou `core/data`) |
| **Écriture** | Dans `saveTransaction` : au lieu de `showSuggestionDialog = true`, publier la suggestion puis `closePage()` — **une ligne de moins** qu'aujourd'hui, et l'écran se ferme immédiatement. | `TransactionCreateViewModel.kt:452-465` |
| **Affichage** | Carte sous la barre d'onglets, **au-dessus du pager** (donc visible sur les 4 onglets, pas seulement l'accueil) — même emplacement que le bandeau permission existant. | `HomeScreen.kt:389` (à côté de `NotificationListenerWarningCard`) |
| **Actions** | « Oui, transférer » → `AddSavingsGoalContributionUseCase` (déjà existant) puis la carte se transforme en confirmation « ✓ 1 500 FCFA épargnés » ; « Plus tard » → dismiss. | `HomeViewModel` + composant dédié |
| **Animation** | Entrée `slideInVertically + fadeIn` avec le ressort `expressiveSmooth`, sortie rapide ; disparition automatique après ~8 s. C'est **le premier vrai usage du motion system** (B8) : la carte doit arriver, pas apparaître. | `MotionTokens.kt` (§4.2) |
| **Cas multi-objectifs** | 2 objectifs concernés → carte résumée (« 2 objectifs · 3 200 FCFA ») qui ouvre une bottom sheet de détail. | composant dédié |

**Conséquence produit à assumer** : un bandeau se rate. Si l'objectif est de maximiser l'épargne, c'est
un recul mesurable ; si l'objectif est que la saisie reste fluide, c'est le bon compromis. Le seul
garde-fou bon marché : laisser le bandeau visible jusqu'à action ou jusqu'à 8 s, et **ne pas** le
réafficher pour la même transaction si l'utilisateur a dit « Plus tard ».

---

## 5. Protocole de mesure (à faire avant/après, sinon on parle dans le vide)

Le module `macrobenchmark/` existe déjà mais ne couvre presque rien :

- `StartupBenchmark.kt` mesure uniquement le démarrage (`StartupTimingMetric`, 5 itérations) ;
- `BaseProfileGenerateTest.kt:20-24` ne profile que `startActivityAndWait()` + `waitForIdle`, alors que
  le profil livré fait 7 190 lignes (`app/src/main/baseline-prof.txt`) : **les parcours du quotidien
  (scroll de l'accueil, ouverture de la création de transaction, sauvegarde) ne sont pas couverts** par
  le profil de compilation. C'est un gain « gratuit » à récupérer.

À ajouter :

| Mesure | Métrique | Parcours |
|---|---|---|
| Démarrage à froid | `StartupTimingMetric` | déjà là, garder |
| Scroll des 4 onglets | `FrameTimingMetric` | fling vertical + swipe horizontal |
| Ouverture / fermeture création de transaction | `FrameTimingMetric` | `startActivityAndWait` + back |
| Saisie + sauvegarde d'une transaction | `FrameTimingMetric` | clavier, catégorie, save |
| Recherche | `FrameTimingMetric` | frappe de 6 caractères |
| Mémoire | `MemoryUsageMetric` | après 30 s de navigation |

Cibles raisonnables : **P95 frame < 16,7 ms** (60 Hz) sur ces parcours, et **démarrage à froid < 1,5 s**
sur un appareil milieu de gamme. Sur appareil, `JankStats` (debug) ou Perfetto pour identifier le
travail fautif frame par frame.

---

## 6. Résumé en une phrase par partie

- **Fluidité** : l'app fait quatre fois le même travail lourd (A1/A2), sur des données qu'elle ne montre
  pas (A4), sans jamais dire qu'elle charge (A3), avec des listes dont les clés empêchent tout recyclage
  propre (A5) — et tout ça continue même quand on ne la regarde pas (A8).
- **Animation** : le savoir-faire est là mais cantonné aux formulaires ; les écrans du quotidien n'ont
  ni transition (B1), ni animation de liste (B2), ni mouvement de chiffres (B3), ni feedback tactile
  (B6), et aucune règle commune ne les relie (B8).

---

# Partie C — Réactivité et question du langage

## 7. « Et si on passait en Rust ? »

**Réponse courte : non.** Pas par conservatisme — parce que le langage n'est pas sur le chemin critique.

### 7.1 « Réactivité » recouvre deux choses distinctes ici

| Sens | État actuel | Conclusion |
|---|---|---|
| **Réactivité perçue** — l'UI répond en moins de 16,7 ms par frame | dégradée par du travail **redondant et inutile** (A1, A2, A4, A7), pas par la vitesse d'exécution du code | le langage n'y change rien |
| **Réactivité du modèle** — les données poussent l'UI | **déjà la bonne** : Room `Flow` → `StateFlow` → Compose | l'architecture est saine ; c'est sa **granularité** qui pèche (4 souscriptions au même flux, 72 collectes sans cycle de vie) |

Autrement dit : l'app est déjà « réactive ». Elle est juste **bavarde** — elle recalcule quatre fois
la même chose et le fait même quand personne ne regarde.

### 7.2 Pourquoi Rust ne résoudrait pas le problème

1. **Le budget est de 16,7 ms par frame** (8,3 ms à 120 Hz). Les coûts qui font sauter des frames
   aujourd'hui : 20–60 ms de mapping **dupliqué ×4** (A2), 40–80 ms de regex **recompilée** à chaque
   frappe (A7). Un passage en Rust gagne peut-être 2–3× sur ces opérations → il resterait 10–30 ms,
   donc **ça saccaderait encore**. Supprimer le travail inutile, c'est ×4 ; changer de langage, c'est
   ×3 sur une part plus petite, pour un coût sans commune mesure.
2. **Le jank est dans l'UI, et l'UI ne peut pas être en Rust.** Mesure, placement, texte, dessin,
   recomposition : tout est dans Compose. La partie qu'on *pourrait* écrire en Rust (mapper, formater,
   filtrer) n'est pas celle qui dessine.
3. **La frontière JNI coûte.** Faire passer 639 transactions en Rust, c'est convertir ou sérialiser
   639 objets à chaque émission : le *marshalling* peut coûter plus que le calcul évité.
4. **Ce qui est déjà natif l'est déjà** : les requêtes Room s'exécutent dans SQLite (C) ; le Kotlin est
   compilé en ART (AOT + R8 + profil de compilation livré). Il n'y a pas de « langage lent » ici —
   il y a du **travail en trop**.
5. **Coût réel** : toolchain NDK, CI, symboles de crash natifs, tests, débogage, et **zéro accès à
   Compose**. Seul point favorable : le build est déjà `arm64-v8a` uniquement
   (`app/build.gradle.kts`), donc une seule ABI à produire. Compter 2 à 4 semaines avant le premier
   gain mesurable — pour un gain inférieur à celui de trois lignes de regex.

### 7.3 Où Rust aurait (peut-être) du sens, plus tard

- analyse statistique sur **des dizaines de milliers** de transactions (mais du SQL `GROUP BY`/`SUM`
  le fait mieux, en C, dans SQLite) ;
- génération massive de PDF/CSV, chiffrement, traitement d'images de reçus **en local** ;
- cœur métier partagé avec un serveur ou une app desktop.

Aucun de ces cas n'est le goulot aujourd'hui. Et si l'objectif réel est de **partager** du code entre
plateformes, la réponse moderne est **Kotlin Multiplatform**, pas Rust.

### 7.4 Les vrais leviers, classés par rapport gain/effort

| Levier | Gain attendu | Effort | Pourquoi |
|---|---|---|---|
| **A12 — index SQLite sur `transaction`** | **> ×10** sur les requêtes filtrées quand l'historique grossit | S (1 migration testée) | Aujourd'hui : scan complet **+ tri** à chaque requête, ×4 à cause de A2 |
| **A7 — regex précompilée** | ×20 sur la frappe en recherche | XS (3 lignes) | 2 750 compilations → 1 |
| **A1 + A2 — moins de pages, moins de souscriptions** | ×4 sur le travail par écriture | S/M | 3 mappings sur 4 disparaissent |
| **A8 — cycle de vie** | supprime tout le travail hors écran | S | 72 sites, mécanique |
| **A5 — clés stables, items virtualisés** | moins de recomposition par tap | M | prérequis des animations (B2) |
| **Profil de compilation couvrant les parcours réels** | −10 à −30 % sur les chemins chauds | S | le harnais existe, le profil est incomplet |
| **Stabilité Compose** (`kotlinx.collections.immutable`) | évite des recompositions inutiles | S | `DashboardState` est `@Stable`, mais ses `List<…>` restent instables pour le compilateur |

**Rust ne figure dans aucune ligne de ce tableau.** Les trois premières lignes coûtent, à elles trois,
moins d'une journée de travail et couvrent l'essentiel du problème.
