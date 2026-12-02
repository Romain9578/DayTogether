# Instructions de développement DayTogether

DayTogether est une application Android d’agenda familial réalisée dans le cadre d’un projet universitaire.

## Stack et organisation

- Utiliser Kotlin, Jetpack Compose et Material 3. Conserver un SDK minimum de 26.
- Appliquer MVVM. Les écrans Compose affichent un état et transmettent les actions de l’utilisateur au ViewModel.
- Exposer l’état de l’écran sous forme de `StateFlow<UiState>` en lecture seule. Garder l’état mutable privé au ViewModel et collecter le flux dans Compose en tenant compte du cycle de vie.
- Accéder aux données via un repository. Confiner la base Room, les DAO et les entités de persistance à la couche données.
- Écrire du code simple, organisé et lisible pour un étudiant. Réutiliser les composants existants et ajouter les dépendances uniquement quand une tâche en a besoin.
- Suivre la structure proposée dans le README et créer les packages au fil des fonctionnalités.

## Interface et traductions

- Placer les textes français de l’interface dans `app/src/main/res/values/strings.xml`.
- Prévoir les traductions anglaises dans `app/src/main/res/values-en/strings.xml` avec les mêmes identifiants. Utiliser les ressources Android pour les textes visibles, les pluriels et les descriptions d’accessibilité.

## Travail dans le dépôt

- Limiter chaque modification au périmètre demandé.
- Ne pas consulter les fichiers contenant des identifiants ou des secrets. Garder ces fichiers hors du dépôt.
- Vérifier les modifications avec `gradlew.bat assembleDebug` et signaler le résultat réel.
- Documenter les séances assistées par IA dans `AI_LOG.md` avec des faits vérifiables et des prompts sans données sensibles.
- Obtenir l’autorisation explicite de l’utilisateur avant tout commit ou push.
