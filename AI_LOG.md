# Journal de développement assisté par IA

Consigner chaque séance avec sa date, le prompt ou son résumé fidèle, les constats, les décisions techniques, les erreurs, les corrections et les vérifications effectuées. Retirer les données sensibles des extraits de prompts et de commandes.

Le journal reprend les étapes représentatives du projet. Les prompts sont résumés à partir des demandes. L’environnement d’assistance documenté est Codex dans Android Studio, via les outils MCP de l’IDE. La famille GPT-6 est attestée pour les deux premières séances. La variante exacte et les modèles des autres séances ne sont pas documentés. Les dates de commit ajoutées comme repères situent les travaux dans Git. Elles peuvent différer de la date des échanges ou des essais manuels. Les choix effectivement retenus ou revus figurent dans les entrées. Aucun rejet supplémentaire n’est attribué sans trace.

## 2 décembre 2026 — Initialisation du projet

**Outil et modèle**  
Codex dans Android Studio, via les outils MCP de l’IDE. Modèle de la famille GPT-6. La variante exacte du modèle n’était pas exposée dans la session.

**Prompt (résumé)**  
Analyser le projet Android et ses dépendances, préparer les instructions permanentes, le journal et le README, compléter le fichier d’exclusions Git et proposer une structure MVVM. Vérifier la compilation debug sans développer de fonctionnalités métier ni modifier les dépendances sans nécessité. Ne consulter aucun fichier sensible et ne réaliser aucun commit ni push.

**Constats**  
Le module `:app` contient une activité avec un écran Compose de démarrage, un thème Material 3 et des exemples de tests. Les versions sont centralisées dans le catalogue Gradle. Il déclare AGP 9.5.3, le plugin Compose de Kotlin 2.2.10 et la BOM Compose 2026.02.01. Le SDK minimum est 26. Les SDK de compilation et cible sont 37. Lifecycle Runtime KTX est déclaré, mais Room ne l’est pas et les sources principales ne contiennent encore ni ViewModel ni repository.

**Décisions**  
Proposer des packages distincts pour les écrans, les ViewModels et les données, puis les créer au fil du développement. Prévoir des ressources Android françaises par défaut et une variante anglaise. Conserver la configuration Gradle existante.

**Vérification, erreurs et corrections**  
`gradlew.bat assembleDebug` a réussi avec Gradle 9.6.0 et un code de sortie de 0. Aucune erreur de compilation ni correction Gradle pendant cette séance.

## 2 décembre 2026 — Interface et navigation

**Outil et modèle**  
Codex dans Android Studio, via les outils MCP de l’IDE. Modèle de la famille GPT-6, variante exacte non exposée.

**Prompt (résumé)**  
Compléter les informations de la première séance, puis créer une interface Compose et Material 3 avec une navigation inférieure à quatre onglets, un calendrier interactif, des thèmes clair et sombre et des ressources Android pour les textes. Respecter MVVM et vérifier la compilation sans ajouter de données fictives, de stockage Room ni de fonctions métier.

**Décisions**  
Créer un fichier par écran, utiliser Navigation Compose 2.9.8 et ajouter les intégrations Compose de Lifecycle et ViewModel. Les ViewModels exposent la date de l’accueil et l’état du calendrier via StateFlow. Le calendrier conserve le mois et le jour sélectionné via SavedStateHandle. Les écrans Profils et Paramètres ont un contenu statique. Les textes sont en français par défaut et traduits en anglais. Le thème suit le réglage système.

**Erreurs et corrections**  
Les inspections de l’IDE ont signalé des références indisponibles pendant l’ajout des sources, ressources et dépendances. La compilation Gradle complète a résolu ces références et a signalé un avertissement Kotlin sur la cible des annotations des identifiants de ressources de la barre d’onglets. Ajout de cibles explicites pour les deux annotations.

**Vérification**  
`gradlew.bat assembleDebug` a réussi avant et après la correction des annotations, avec un code de sortie de 0. La vérification a porté sur la compilation. Aucun essai visuel sur un appareil ou un émulateur pendant cette séance.

## 2 décembre 2026 — Correction de la déclaration de package

L’utilisateur a détecté 12 erreurs de syntaxe à la ligne 1 de `MainActivity.kt` lors de sa vérification manuelle avec `.\gradlew.bat assembleDebug --console=plain`.

La ligne contenait `.\gradlew.bat assembleDebugpackage com.daytogether.app`. Le texte de la commande Gradle était collé devant `package`, ce qui rendait la déclaration Kotlin invalide et déclenchait des diagnostics sur les déclarations et les imports. La première ligne a été rétablie à `package com.daytogether.app`.

La relance de `.\gradlew.bat assembleDebug --console=plain` a affiché `BUILD SUCCESSFUL` avec un code de sortie de 0. Une seconde vérification a forcé l’exécution de `:app:compileDebugKotlin` et a également affiché `BUILD SUCCESSFUL`.

## 2 décembre 2026 — Synchronisation de la sélection du calendrier

L’utilisateur a testé DayTogether manuellement sur un émulateur Android. Les quatre écrans s’affichaient correctement et la navigation fonctionnait. Il a constaté que le calendrier pouvait afficher décembre 2026 alors que la date sélectionnée indiquait le 20 janvier 2027.

Le ViewModel modifiait le mois affiché sans mettre à jour le jour sélectionné. L’écran utilisait ces deux valeurs pour la grille et la carte de détail. Le ViewModel déduit désormais le mois de la date sélectionnée. Le changement de mois conserve le numéro du jour quand il existe et choisit le dernier jour du mois sinon. La restauration réconcilie les anciennes valeurs sauvegardées en conservant le mois précédemment affiché. Le design de l’écran est inchangé.

Cinq tests unitaires couvrent le changement d’année dans les deux sens, février avec et sans année bissextile, la sélection d’un jour et la restauration d’un ancien état incohérent. `.\gradlew.bat assembleDebug testDebugUnitTest --console=plain` a affiché `BUILD SUCCESSFUL` avec un code de sortie de 0.

## 2 décembre 2026 — Persistance et gestion des profils

**Prompt (résumé)**  
Intégrer Room et créer la gestion des profils avec huit couleurs au minimum, des initiales, la modification et la suppression confirmée. Valider les noms, conserver les thèmes et traductions et vérifier la compilation et les tests.

**Réalisation**  
Ajout de Room 2.8.4 et de KSP 2.3.14 au catalogue Gradle. La base locale version 1 est ouverte via une instance unique, avec le schéma exporté sous `app/schemas/`. Le DAO expose la liste des profils au repository, et le ViewModel expose l’état de l’écran par StateFlow. L’écran propose huit couleurs pastel, des cartes avec initiales et la création, la modification et la suppression avec confirmation. Les noms vides sont refusés et la saisie est limitée à 30 caractères. Les libellés ont été ajoutés en français et en anglais.

**Erreurs et corrections**  
PowerShell a séparé l’argument Gradle qui filtrait le test instrumenté. La relance a transmis cet argument entre guillemets. La compilation du test a ensuite montré que RoomDatabase ne pouvait pas utiliser l’extension Kotlin `use` dans cette configuration. Le test ferme désormais explicitement la base dans un bloc `finally`.

**Vérifications**  
`.\gradlew.bat assembleDebug testDebugUnitTest --console=plain` a affiché `BUILD SUCCESSFUL`. Les deux nouveaux tests unitaires couvrent la création, la modification, la suppression et les limites de nom. Le test instrumenté de réouverture de la base a compilé et l’APK de test a été assemblé. Gradle n’a détecté aucun appareil connecté pour l’exécuter.

**Validation manuelle sur émulateur Android**  
L’utilisateur a effectué les vérifications suivantes et a accepté les fonctionnalités testées.

| Vérification | Résultat |
| --- | --- |
| Création de trois profils | Réussite |
| Sélection des couleurs | Réussite |
| Affichage des initiales | Réussite |
| Modification de « Maman » en « MAMANTest » et changement du rose vers le vert | Réussite |
| Suppression du profil « Famille » | Réussite |
| Tentative de création avec un nom vide | Réussite, le bouton « Save » était désactivé |
| Conservation des profils après arrêt et relance de l’application | Réussite |

## 2 décembre 2026 — Gestion des événements

**Prompt (résumé)**  
Ajouter les événements dans Room en conservant les profils existants. Permettre leur création, leur consultation, leur modification et leur suppression. Afficher les événements à venir dans l’accueil et les événements du jour dans le calendrier, avec les couleurs des profils.

**Réalisation**  
Room passe à la version 2 avec une migration automatique depuis la version 1. Les schémas des deux versions sont exportés. Chaque événement référence un profil par une clé étrangère avec suppression restreinte. La suppression d’un profil lié affiche un message explicatif. Le formulaire utilise les sélecteurs Material 3 de date et d’heure et vérifie le titre et le profil. Le calendrier conserve sa logique de sélection et affiche jusqu’à trois couleurs distinctes par jour. Depuis le calendrier, la date sélectionnée est proposée à la création. Les libellés sont disponibles en français et en anglais.

**Erreur et correction**  
La première compilation a signalé que la propriété de validation de la saisie manuelle de l’heure n’était pas disponible dans la version de Material 3 utilisée par le projet. Le formulaire utilise le sélecteur Material 3 à cadran.

**Vérifications**  
`assembleDebug` et `testDebugUnitTest` ont réussi. Deux nouveaux tests unitaires couvrent la validation du titre et du profil, puis la création, la modification et la suppression. Le test instrumenté couvre la migration d’une base version 1, la conservation d’un profil, la persistance et l’ordre des événements ainsi que la protection du profil associé. `assembleDebugAndroidTest` a réussi. Le test instrumenté n’a pas pu être exécuté. Gradle n’a détecté aucun appareil connecté et l’émulateur démarré ensuite n’était plus joignable lors de l’installation.

**Validation manuelle sur émulateur**  
L’utilisateur a confirmé la réussite des huit vérifications suivantes.

- Conservation des anciens profils après la migration Room.
- Création, modification et suppression des événements.
- Sélection de la date, de l’heure, du profil et de la catégorie.
- Affichage des événements sur l’accueil et dans le calendrier.
- Affichage des indicateurs de couleur.
- Conservation des événements après redémarrage.
- Refus de la création d’un événement sans titre.
- Blocage de la suppression d’un profil associé à un événement.

**Défaut ergonomique et correction**  
L’utilisateur a signalé que la fenêtre de suppression d’un profil associé conservait un bouton rouge « Delete » sans action possible. L’écran observe désormais les associations et présente directement le motif du blocage avec un seul bouton « OK ». La requête de suppression protégée et la clé étrangère Room continuent d’empêcher la suppression d’un profil utilisé, même si une association apparaît au dernier moment.

**Vérification de la correction**  
`.\gradlew.bat assembleDebug testDebugUnitTest --console=plain` a affiché `BUILD SUCCESSFUL` avec un code de sortie de 0. La correction de la fenêtre a été vérifiée par compilation et tests unitaires.

## 2 décembre 2026 — Filtres des événements

**Prompt (résumé)**  
Ajouter une sélection multiple de profils et un filtre par catégorie, partagés entre l’accueil et le calendrier. Permettre de combiner les critères, de les réinitialiser et de filtrer les indicateurs du calendrier.

**Réalisation**  
Le ViewModel des événements conserve les filtres dans son StateFlow au niveau de l’activité. Les deux écrans utilisent la même liste filtrée tout en conservant leurs règles de date. Une sélection retient les événements des profils cochés et, si une catégorie est choisie, de cette catégorie. Le composant Material 3 partagé affiche les critères actifs, le bouton de réinitialisation et des libellés français et anglais. Les états vides distinguent les résultats filtrés. Le stockage Room et les données existantes sont inchangés.

**Erreurs et vérifications**  
Certaines écritures dans Android Studio ont dépassé le délai de réponse. Les fichiers concernés ont été vérifiés ou réécrits avant la compilation. `.\gradlew.bat assembleDebug testDebugUnitTest --console=plain` a affiché `BUILD SUCCESSFUL`. Quatre nouveaux tests unitaires couvrent la sélection de plusieurs profils, le filtre par catégorie, les critères combinés et leur réinitialisation. La rotation et le rendu des filtres n’ont pas été vérifiés sur émulateur pendant cette séance.

**Validation manuelle ultérieure sur émulateur Android**  
L’utilisateur a confirmé la réussite des neuf vérifications suivantes.

- Filtrage par profil.
- Filtrage par catégorie.
- Combinaison des deux critères.
- Sélection simultanée de plusieurs profils.
- Affichage correct en l’absence de résultat.
- Réinitialisation des filtres.
- Conservation des filtres entre l’accueil et le calendrier.
- Conservation des filtres après rotation de l’écran.
- Affichage correct des indicateurs de couleur du calendrier.

**Vérification Gradle**  
`assembleDebug` a réussi. `testDebugUnitTest` a été relancé avec `--rerun` pour exécuter les tests même si les résultats étaient à jour. Gradle a affiché `BUILD SUCCESSFUL` dans les deux cas.

## Gestion des checklists

**Repère Git** · 2 décembre 2026, commit `77cdfd4`.

### Prompt (résumé)

Ajouter un onglet Checklists pour créer des listes communes ou liées à un profil, gérer leurs tâches et afficher leur progression. Préserver les données existantes par une migration Room et protéger la suppression des profils associés.

### Réalisation

La migration automatique Room 2 → 3 ajoute les tables des checklists et de leurs tâches. Les deux relations utilisent des clés étrangères. Un profil lié reste protégé contre la suppression, et la suppression confirmée d’une checklist supprime ses tâches. Le repository vérifie les titres et les textes, et le ViewModel expose l’état par StateFlow. L’onglet affiche les listes, les compteurs, les barres de progression et les tâches avec cases à cocher et texte barré. Les nouveaux libellés sont disponibles en français et en anglais.

### Vérifications

`.\gradlew.bat assembleDebug testDebugUnitTest --console=plain` a affiché `BUILD SUCCESSFUL`. Quatre nouveaux tests unitaires couvrent la gestion des listes, leur réattribution, la gestion des tâches, les entrées vides et la progression. Le test instrumenté couvre la migration à partir du schéma version 2, la conservation des profils et événements, la persistance des tâches, la protection des profils et la suppression en cascade. `assembleDebugAndroidTest` a réussi. Le test instrumenté et la vérification visuelle n’ont pas été exécutés sur émulateur pendant cette séance.

### Validation manuelle ultérieure sur émulateur Android

L’utilisateur a confirmé la réussite des dix vérifications suivantes.

- Création de plusieurs checklists.
- Association à un profil ou partage avec toute la famille.
- Ajout, modification et suppression des tâches.
- Validation et dévalidation des tâches.
- Calcul automatique de la progression.
- Renommage des checklists.
- Blocage de la suppression des profils associés à une checklist.
- Suppression des checklists.
- Conservation des tâches et de leur état après redémarrage.
- Conservation des profils et événements existants après la migration Room.

### Vérification Gradle

`.\gradlew.bat assembleDebug testDebugUnitTest --rerun --console=plain` a affiché `BUILD SUCCESSFUL` avec un code de sortie de 0. L’APK debug a été assemblé et les tests unitaires ont été réexécutés.

## Rappels d’événements

**Repère Git** · 2 décembre 2026, commit `d40de82`.

### Prompt (résumé)

Ajouter les rappels locaux configurables dans les événements, les réglages d’autorisation, la reprogrammation après redémarrage et une migration Room qui préserve les données.

### Réalisation

La vérification initiale a confirmé que le projet ne contenait ni planificateur de rappels ni canal de notification. La migration automatique Room 3 → 4 ajoute une colonne avec « Aucun rappel » par défaut. Les sept choix sont disponibles en français et en anglais dans le formulaire et le choix figure dans les détails. La notification ouvre les détails de l’événement. Elle affiche son titre, sa date, son heure et son profil.

AlarmManager programme les rappels futurs et un BroadcastReceiver vérifie l’événement avant d’envoyer la notification via NotificationCompat. Une alarme inexacte prend le relais si l’accès aux alarmes exactes manque. La déduplication utilise l’identifiant de l’événement et l’instant prévu. Les rappels sont actualisés lors des modifications, annulés lors des suppressions et reprogrammés après redémarrage. La page Paramètres expose les réglages Android et signale les retards possibles.

### Vérifications

`.\gradlew.bat assembleDebug testDebugUnitTest assembleDebugAndroidTest --console=plain` a affiché `BUILD SUCCESSFUL`. Quatre nouveaux tests unitaires couvrent les délais, les rappels passés, le changement d’heure et la déduplication. Le test du repository vérifie aussi l’enregistrement d’un choix de rappel. Le schéma version 4 conserve les quatre tables et définit la bonne valeur par défaut. Le test instrumenté 3 → 4 a compilé. La migration réelle et la réception des notifications, dont la reprogrammation après redémarrage, n’ont pas été exécutées sur émulateur pendant cette séance.

### Validation manuelle ultérieure sur émulateur Android

L’utilisateur a confirmé cinq vérifications réussies.

- Gestion des autorisations.
- Réception à l’heure programmée lorsque l’application était en arrière-plan.
- Ouverture de l’événement depuis la notification.
- Réception du rappel après modification de l’heure de l’événement.
- Annulation du rappel après suppression de l’événement.

### Tests restant à effectuer

- Redémarrage de l’appareil avec un rappel futur, puis vérification de sa réception sans rouvrir DayTogether.
- Réception d’un rappel sans accès aux alarmes exactes, avec vérification du message sur les retards possibles et de l’absence de doublon.
- Exécution sur appareil du test instrumenté de migration Room 3 → 4, précédemment compilé.

### Vérification Gradle

`.\gradlew.bat assembleDebug testDebugUnitTest --rerun --console=plain` a affiché `BUILD SUCCESSFUL` avec un code de sortie de 0. L’APK debug a été assemblé et les tests unitaires ont été réexécutés.

## Jours fériés français

**Repère Git** · 2 décembre 2026, commit `f8d2844`.

### Prompt (résumé)

Afficher les jours fériés de France métropolitaine depuis l’API officielle, les mettre en cache par année et permettre de les masquer dans les paramètres. Préserver les données existantes et l’affichage des événements personnels.

### Réalisation

Retrofit et Gson lisent la réponse annuelle de l’API calendrier.api.gouv.fr. Le repository vérifie les dates et libellés, puis enregistre l’année dans Room. Le cache est réutilisé pendant 30 jours et reste disponible hors connexion, y compris si une actualisation échoue. La migration automatique 4 → 5 ajoute le cache et le schéma version 5 conserve les quatre tables existantes. Le calendrier affiche un losange et le nom officiel du jour sélectionné indépendamment des filtres. Un réglage persistant permet de masquer ces jours. Les nouveaux libellés sont traduits en français et en anglais, et les noms officiels restent ceux de l’API.

### Vérifications

`.\gradlew.bat assembleDebug testDebugUnitTest --console=plain` a affiché `BUILD SUCCESSFUL`. Cinq nouveaux tests unitaires utilisent des réponses HTTP simulées pour vérifier les URL de plusieurs années, la conversion des dates, la réutilisation et la conservation du cache, ainsi que les erreurs réseau, HTTP et JSON. Une requête directe à l’API officielle pour la métropole en 2027 a également réussi et confirmé le format date → nom. La migration et le rendu n’ont pas été exécutés sur émulateur pendant cette séance.

### Validation manuelle ultérieure sur émulateur Android

L’utilisateur a confirmé six vérifications réussies.

- Affichage des jours fériés en 2026 et 2027.
- Distinction visuelle des jours fériés.
- Conservation de l’affichage des événements personnels.
- Indépendance des filtres de profils.
- Activation et désactivation de l’affichage des jours fériés.
- Consultation hors connexion en mode avion.

La consultation en mode avion est validée. La persistance des jours fériés après redémarrage reste à vérifier.

### Vérification Gradle

`.\gradlew.bat assembleDebug testDebugUnitTest --rerun --console=plain` a affiché `BUILD SUCCESSFUL` avec un code de sortie de 0. L’APK debug a été assemblé et les tests unitaires ont été réexécutés.

## Refonte de l’interface

**Repère Git** · 2 décembre 2026, commit `841ca47`.

### Prompt (résumé)

Harmoniser les cinq écrans, moderniser les formulaires et l’identité visuelle, améliorer la lisibilité en thème sombre et vérifier l’affichage en portrait et en paysage.

### Réalisation

Le thème Material 3 harmonise les surfaces, la typographie et les formes. L’icône adaptative représente un calendrier bleu avec un cœur. L’accueil affiche la date et les compteurs d’événements du jour et de tâches restantes. Il utilise un bouton flottant et des cartes aux couleurs des profils. Le calendrier conserve ses marqueurs et propose un retour à aujourd’hui. Les cartes des profils et checklists sont plus compactes. Les checklists affichent la progression en pourcentage. Les paramètres sont répartis en sections et les formulaires partagent un conteneur défilant qui tient compte du clavier. La navigation s’affiche en rail dans les fenêtres paysage suffisamment larges. Le schéma Room et les dépendances sont inchangés.

### Vérifications

`.\gradlew.bat assembleDebug testDebugUnitTest --console=plain` a affiché `BUILD SUCCESSFUL`, y compris pour le nouveau test de retour à aujourd’hui et de restauration de la date. Les huit paires de couleurs principales vérifiées par calcul ont des rapports de contraste compris entre 6,93:1 et 15,56:1.

L’APK a été déployé sur l’émulateur API 37. La première capture a échoué après une déconnexion ADB. Les captures suivantes ont permis d’inspecter l’accueil, le calendrier, les paramètres et le formulaire d’événement en portrait sombre, ainsi que le calendrier et la navigation latérale en paysage sombre. Le défilement avec le clavier effectivement affiché n’a pas été confirmé.

## 4 décembre 2026 — Isolation des tests instrumentés

Lors d’une exécution antérieure de `connectedDebugAndroidTest`, l’utilisateur a constaté que ses profils, événements et checklists avaient disparu malgré `BUILD SUCCESSFUL`. Ce résultat Gradle atteste la fin des tests. La cause exacte de la disparition reste non établie dans les éléments consignés. Le paquet dédié a été retenu pour séparer le stockage des tests de celui de l’application principale.

### Prompt (résumé)

Isoler les tests instrumentés du paquet principal et vérifier les APK et la nouvelle tâche Gradle sans installer l’application ni exécuter des tests sur l’émulateur.

### Réalisation

Le type de build `instrumentation` reprend la configuration de débogage et ajoute le suffixe `.instrumentation`. Le runner et le contexte utilisé par les tests Room vérifient le paquet cible avant toute opération de test. Chaque test Room conserve son fichier temporaire au nom unique. Le code des notifications et les permissions ont été examinés. Les intents visent des composants explicites et les réglages utilisent le nom du paquet du contexte. Le schéma Room et ses migrations sont inchangés.

### Vérifications

Le changement de `testBuildType` avait déplacé la tâche des tests unitaires par défaut. La variante debug a été réactivée pour les tests unitaires via la configuration des tests hôtes. `assembleDebug`, `assembleInstrumentation`, `testDebugUnitTest --rerun` et `assembleInstrumentationAndroidTest` ont affiché `BUILD SUCCESSFUL` lors de la vérification finale.

La liste des tâches Gradle confirme la présence de `:app:connectedInstrumentationAndroidTest`. L’examen des APK avec AAPT a confirmé le paquet `com.daytogether.app` et le libellé DayTogether pour l’application normale, ainsi que le paquet `com.daytogether.app.instrumentation` et le libellé DayTogether Test pour la variante. Le manifeste de l’APK de tests désigne `com.daytogether.app.instrumentation` comme cible et `IsolatedTestRunner` comme runner. Aucun APK n’a été installé ni désinstallé. L’exécution sur émulateur attend la création des données témoins.

### Validation manuelle du 4 décembre 2026

Les rapports de cette validation indiquent 28 tests unitaires et 5 tests instrumentés isolés réussis. L’utilisateur a vérifié la conservation des profils, événements, checklists et tâches après fermeture de l’application, redémarrage de l’émulateur et exécution des tests instrumentés isolés.

## Corrections issues de l’audit de 46f7797

**Repère Git** · 4 décembre 2026, commit `62b1250`.

### Prompt (résumé)

Auditer la robustesse du projet, puis protéger la lecture du cache des jours fériés, préserver un brouillon lors de l’ouverture d’un rappel et rendre les échecs de programmation explicites, avec réessai et tests ciblés.

### Réalisation

Le repository des jours fériés protège la première lecture Room et écarte les dates locales invalides sans perdre les entrées valides. Une erreur de lecture affiche l’état indisponible avec réessai. Un cache partiellement valide reste utilisable hors connexion. Les annulations continuent de se propager.

Une notification attend la fin de l’édition en cours. Le ViewModel vérifie que l’événement demandé existe avant de sélectionner ses détails et écarte les demandes devenues obsolètes.

Le planificateur distingue alarme exacte, alarme inexacte, absence de rappel à programmer et échec. Si l’événement est enregistré mais que la planification échoue, un dialogue distinct propose de réessayer la planification seule. Le repli inexact et les traductions françaises et anglaises sont conservés.

### Vérifications

`assembleDebug` et `testDebugUnitTest --rerun` ont réussi. Le rapport indique 40 tests unitaires réussis, dont 12 nouveaux cas sur le cache, l’ouverture des notifications avec brouillon et les erreurs de programmation. Les APK de la variante isolée ont été assemblés avec succès. Le manifeste de test confirme la cible `com.daytogether.app.instrumentation`. La première tentative sur l’émulateur a échoué car Gradle ne détectait plus l’appareil. Les tentatives avec `--serial` ont ensuite échoué dans le filtre d’appareils d’AGP avec `UnsupportedOperationException`. Après avoir vérifié que seul l’émulateur attendu était connecté, la relance de `:app:connectedInstrumentationAndroidTest --rerun` sans `--serial` a affiché `BUILD SUCCESSFUL`. Le rapport indique 5 tests instrumentés isolés réussis. L’ancienne variante instrumentée debug n’a pas été utilisée.

### Vérifications manuelles du 4 décembre 2026 après installation des corrections

L’utilisateur a confirmé les résultats suivants.

- Les profils, événements et checklists étaient toujours présents.
- La progression de la checklist vérifiée est restée à 33 %.
- Les jours fériés s’affichaient correctement.
- Une notification a été reçue après activation des permissions Android.
- Le brouillon a été conservé lors du clic sur la notification.
- Les détails de l’événement se sont ouverts automatiquement après fermeture volontaire du brouillon.

Le dialogue de réessai en cas d’échec de programmation d’un rappel reste à vérifier visuellement.

## Association facultative des checklists aux événements

**Repère Git** · 4 décembre 2026, commit `28b98a7`.

### Prompt (résumé)

Ajouter une liaison facultative entre checklists et événements, afficher la progression et ouvrir les tâches depuis les détails d’un événement. Préserver les données existantes par une migration Room et compiler les tests isolés sans démarrer d’émulateur.

### Réalisation

La migration manuelle 5 → 6 ajoute en place la colonne nullable `eventId`, un index et une clé étrangère `ON DELETE SET NULL`. Les migrations précédentes restent enregistrées. Les checklists existantes restent indépendantes. La suppression d’un événement retire le lien de ses checklists tout en conservant leurs profils, tâches et progression.

Le formulaire permet de sélectionner un événement ou de retirer le lien. Chaque événement peut avoir plusieurs checklists. Ses détails affichent leur progression et ouvrent l’onglet Checklists sur la liste choisie. Les nouveaux libellés sont disponibles en français et en anglais.

### Vérifications

`.\gradlew.bat assembleDebug testDebugUnitTest --rerun assembleInstrumentationAndroidTest --console=plain` a affiché `BUILD SUCCESSFUL`. Les 42 tests unitaires ont réussi, dont deux nouveaux sur l’association, la dissociation, les checklists indépendantes et la progression. Le SQL de migration a été exécuté avec succès dans une base SQLite en mémoire issue du schéma v5. La vérification a confirmé l’index, la clé étrangère et la conservation des données après suppression de l’événement associé.

Le test instrumenté isolé 5 → 6 a compilé. Il vérifie la conservation des données, l’association de plusieurs checklists, leur dissociation et la conservation des tâches et de leur progression. Aucun émulateur n’a été démarré et aucun test instrumenté n’a été exécuté pendant cette séance.

### Validation manuelle ultérieure du 4 décembre 2026

L’utilisateur a confirmé les sept vérifications suivantes.

- Conservation des données après la migration Room 5 → 6.
- Association de checklists existantes à des événements.
- Accès direct aux tâches depuis les détails d’un événement.
- Actualisation de la progression de 33 % à 67 %.
- Association de plusieurs checklists et dissociation manuelle.
- Conservation des checklists et des tâches après suppression de l’événement associé.
- Conservation des données après redémarrage et exécution des tests instrumentés isolés.

### Résultats des rapports existants

Le rapport `testDebugUnitTest` du 4 décembre à 12 h 04 indique **42 tests réussis**. Le rapport `connectedInstrumentationAndroidTest` du 4 décembre à 12 h 18 indique **6 tests réussis**, dont `ChecklistEventMigrationTest`. Les deux rapports indiquent zéro échec et zéro test ignoré. Aucun test ni émulateur n’a été lancé pour cette mise à jour documentaire.

## Finition de DayTogether depuis `28b98a7`

**Repère Git** · 5 décembre 2026, commit `3459369`.

### Demande

Rendre l’action Enregistrer accessible avec le clavier ouvert, examiner les formulaires dans les deux orientations et la restauration des brouillons et des filtres, retirer les ressources inutilisées et le test d’addition, puis vérifier les traductions, les données fictives et l’icône.

### Réalisation

- Les formulaires d’événement, de profil, de checklist et de tâche partagent un dialogue Material 3 qui tient compte du clavier et des marges système. Les champs défilent et les actions occupent une zone séparée. Le sélecteur de date est défilant pour les fenêtres basses.
- Les ViewModels sauvegardent dans `SavedStateHandle` les brouillons, les filtres, la checklist sélectionnée et le rappel différé. Une fermeture volontaire efface le brouillon. Une date de brouillon illisible est ignorée et les filtres restent restaurables.
- Les icônes Android du modèle, les palettes inutilisées et le test d’addition ont été retirés. Les commentaires d’exemple ont été enlevés des règles de sauvegarde en conservant leur configuration effective. La base Room et ses migrations sont inchangées.

### Vérifications et limites

- `assembleDebug` et `testDebugUnitTest --rerun` ont affiché `BUILD SUCCESSFUL`. Le rapport indique 45 tests réussis, zéro échec et zéro test ignoré. Les quatre nouveaux cas vérifient la restauration groupée du brouillon d’événement, des filtres et du rappel différé, l’effacement après fermeture et réinitialisation, la restauration des brouillons de profil et de checklist avec leurs associations, et le traitement d’une date invalide.
- La comparaison des ressources a relevé 128 entrées dans chaque langue, avec les mêmes identifiants, arguments de format et quantités de pluriels. La recherche dans les sources de production n’a relevé aucun texte factice ni mécanisme de préremplissage de Room. L’icône adaptative personnalisée est référencée pour les deux variantes d’icône du lanceur.
- Les formulaires ont été revus dans le code pour les deux orientations. La vérification visuelle avec le clavier, y compris dans une fenêtre très basse, et la recréation réelle du processus restent à tester sur Android. Les tests unitaires reconstruisent l’état du ViewModel à partir d’un nouveau `SavedStateHandle`. Ils ne reproduisent pas l’arrêt réel du processus. Aucun émulateur ni test instrumenté n’a été lancé.

## Correction des formulaires en paysage — 5 décembre 2026

**Prompt (résumé)** · Rendre les champs de saisie accessibles quand le clavier réduit la hauteur en paysage, vérifier les quatre types de formulaire et conserver le comportement en portrait.

L’utilisateur a constaté en test manuel qu’avec le clavier ouvert en paysage, le formulaire de création d’événement affichait son titre et les boutons Annuler et Enregistrer, tandis que les champs disparaissaient. En portrait, le formulaire fonctionnait correctement.

Après application des marges du clavier, le titre et les boutons fixes du dialogue Material 3 pouvaient prendre toute la hauteur disponible. Le dialogue partagé s’ouvre désormais en plein écran en paysage. Le titre, les champs et les boutons défilent ensemble au-dessus du clavier. La revue du code a confirmé que les éditeurs d’événement, de profil, de checklist et de tâche utilisent cette disposition. Le dialogue de portrait et la confirmation de suppression de checklist conservent leur présentation.

`assembleDebug` et `testDebugUnitTest --rerun` ont affiché `BUILD SUCCESSFUL`. Le rapport indique 45 tests réussis, zéro échec et zéro test ignoré. Aucun émulateur ni test instrumenté n’a été lancé. Le rendu de la correction avec le clavier ouvert reste à confirmer sur appareil dans les deux orientations.

## Livrables universitaires pour la fiche DayTogether — 5 décembre 2026

La demande portait sur la préparation du titre, des descriptions et de la politique de confidentialité, l’export de l’icône existante et la création d’un dossier pour les futures captures réelles.

Les textes de `store/` décrivent les fonctionnalités disponibles. La politique de confidentialité s’appuie sur le manifeste, les règles de sauvegarde Android et le client des jours fériés. La description courte compte 62 caractères. Les couches de couleur de l’icône adaptative ont été exportées en PNG et le fichier a été décodé pour confirmer ses dimensions de 512 × 512 pixels. Le dossier `store/screenshots/` a été réservé aux futures captures.

`assembleDebug` a affiché `BUILD SUCCESSFUL`. Aucun fichier Kotlin n’a été modifié et aucun émulateur n’a été démarré.

## README final pour le rendu de Licence 3 — 5 décembre 2026

Le README présente le besoin, les fonctionnalités livrées, l’architecture MVVM, Room et les migrations, le mode hors connexion, les permissions, les commandes et les limites. Les six captures fournies ont été renommées pour remplacer `.png.png` par `.png`. Le décodage a confirmé six PNG de 1080 × 2400 pixels, intégrés en deux rangées avec accès aux originaux.

Les deux rapports Gradle consultés indiquent 45 tests unitaires et 6 tests instrumentés isolés réussis, avec zéro échec et zéro test ignoré dans chaque suite. `assembleDebug` a affiché `BUILD SUCCESSFUL`. Les rapports ont été consultés sans rejouer les tests ni démarrer d’émulateur.

## Bilan technique — 6 décembre 2026

### Résultats confirmés

- Les derniers rapports locaux indiquent **45 tests unitaires réussis** et **6 tests instrumentés isolés réussis**, avec **zéro échec et zéro test ignoré** dans chacune des deux suites. Les rapports ont été consultés sans relancer les tests.
- Room est en **version 6**. Le rapport instrumenté comprend le test de la migration 5 → 6. L’utilisateur a confirmé manuellement la conservation des données après cette migration, après redémarrage et après l’exécution des tests instrumentés isolés.
- Le [README.md](README.md) et le [dossier store/](store/) sont finalisés pour le rendu. Le README intègre les **six captures réelles** fournies, et le dossier contient les textes de présentation, la politique de confidentialité et l’icône exportée.
- Pour cette finalisation, la demande était de vérifier le journal, de conserver ses entrées et d’ajouter un bilan documenté et réflexif. Les dates ajoutées ont été rapprochées de l’historique Git. `assembleDebug` a affiché `BUILD SUCCESSFUL`. Aucun test ni émulateur n’a été lancé et aucune donnée n’a été modifiée.

### Vérifications qui restent ouvertes

Le journal ne consigne pas de nouvelle validation sur appareil du formulaire en paysage avec le clavier depuis la correction, ni de reproduction réelle de la restauration des brouillons après interruption du processus. La réception des rappels après redémarrage et sans accès aux alarmes exactes, ainsi que l’affichage du dialogue de réessai en cas d’échec de programmation, restent aussi à valider sur appareil.

## Bilan réflexif sur l’utilisation de l’IA

L’IA m’a fait gagner du temps sur la structure du code Kotlin, les écrans Jetpack Compose et les migrations Room. Je pouvais partir d’une proposition, l’examiner, puis vérifier le résultat sur l’application. J’ai avancé par étapes, du calendrier aux checklists et aux rappels, avec des essais manuels et des commits Git réguliers pour garder des repères. Cette façon de travailler m’a aidé à repérer les régressions et à retrouver les décisions prises à chaque étape.

La disparition de mes données après les premiers tests instrumentés a marqué le projet. Gradle affichait pourtant `BUILD SUCCESSFUL`. La cause exacte est restée incertaine, mais l’incident a motivé la création d’une application de test avec son propre paquet et son propre stockage. J’ai ensuite vérifié la conservation de mes données après les tests isolés. Le clavier m’a donné une autre leçon. Le premier ajustement rendait les boutons accessibles, puis un essai en paysage a montré que les champs pouvaient disparaître. Ce cas a conduit au formulaire plein écran défilant, dont le rendu reste à confirmer sur appareil.

L’audit m’a aidé à examiner des cas qui passent facilement inaperçus en usage normal, comme une lecture locale qui échoue, une notification qui arrive pendant la rédaction d’un brouillon ou un rappel qui ne peut pas être programmé. J’ai mieux compris la séparation entre l’interface, l’état et les données, le rôle des migrations et ce que les différents types de tests permettent de vérifier. Une proposition de l’IA peut compiler et rester inadaptée à un usage réel. La vérification humaine reste indispensable, en particulier pour l’ergonomie et la conservation des données.

Dans un prochain projet, j’isolerais les tests instrumentés dès le début. Je définirais aussi plus tôt des scénarios de validation pour les migrations, le mode hors connexion, le clavier et le redémarrage afin de pouvoir les rejouer à chaque étape.
