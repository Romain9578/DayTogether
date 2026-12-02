# DayTogether

DayTogether est une application Android d’agenda familial réalisée dans le cadre d’un projet universitaire. Elle vise à réunir le planning et les listes de tâches de la famille dans une même application.

## Fonctionnalités prévues

- Gestion de plusieurs profils avec une couleur personnalisée pour chacun.
- Création et gestion des événements dans un calendrier mensuel.
- Filtres pour choisir les événements affichés, notamment par profil.
- Checklists pour suivre les tâches à effectuer.
- Notifications de rappel.

## État du projet

Le module Android `:app` contient un écran Compose de démarrage et le thème Material 3. L’application prend en charge Android 8.0 (API 26) et versions ultérieures. Le projet configure les SDK de compilation et cible sur l’API 37.

La prochaine étape de développement s’appuiera sur MVVM, ViewModel et StateFlow pour l’état des écrans, des repositories pour l’accès aux données et Room pour le stockage local. Les textes de l’interface seront en français par défaut dans `res/values/strings.xml`, avec une traduction anglaise prévue dans `res/values-en/strings.xml`.

## Structure de packages proposée

Sous `app/src/main/java/com/daytogether/app/` :

| Package | Responsabilité |
| --- | --- |
| `ui.calendar`, `ui.profile`, `ui.event`, `ui.checklist` | Écrans Compose et composants propres à chaque fonctionnalité |
| `ui.components`, `ui.theme` | Composants partagés et thème Material 3 |
| `presentation.calendar`, `presentation.profile`, `presentation.event`, `presentation.checklist` | ViewModels et états des écrans |
| `data.model` | Modèles utilisés dans les échanges avec les repositories |
| `data.repository` | Accès aux données et conversion des entités Room en modèles |
| `data.local` | Base Room, DAO et entités |
| `reminder` | Planification des rappels et affichage des notifications Android |

Les événements de l’interface sont transmis au ViewModel, qui appelle le repository. Le repository accède à Room et renvoie des données que le ViewModel transforme en état d’affichage.

## Compilation

Depuis la racine du dépôt sous Windows, avec le SDK Android configuré dans Android Studio :

```powershell
.\gradlew.bat assembleDebug
```
