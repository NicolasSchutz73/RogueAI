# RogueAI Override

Jeu mobile Android multijoueur coopératif où les joueurs doivent empêcher une IA de prendre le contrôle du monde.

## Fonctionnalités

- Création et rejoindre des salles de jeu
- Lobby avec système de "prêt"
- Gameplay avec panels de contrôle (Toggle/Slider)
- Jauge de menace en temps réel
- Communication WebSocket temps réel

## Architecture

- **MVVM** : Model-View-ViewModel
- **Jetpack Compose** : UI déclarative
- **StateFlow** : Gestion d'état réactive
- **OkHttp** : WebSocket et REST API
- **kotlinx.serialization** : Parsing JSON

## Structure

```
app/src/main/java/com/example/rogue/
├── MainActivity.kt           # Point d'entrée
├── repository/               # Communication serveur
├── websocket/                # WebSocket listener
├── data/                     # Modèles de données
└── ui/
    ├── screens/              # Écrans Compose
    ├── navigation/           # Routes
    └── *ViewModel/           # Logique métier
```

## Technologies

- Kotlin
- Jetpack Compose
- OkHttp WebSocket
- Material Design 3
