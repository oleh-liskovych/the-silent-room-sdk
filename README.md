# The Silent Room SDK

Kotlin Multiplatform SDK for The Silent Room messaging application.

## Targets

- **Android** (JVM)
- **iOS** (arm64, x64, simulator)
- **JavaScript** (browser, Node.js)

## Architecture

```
src/
├── commonMain/     # Shared business logic
│   └── kotlin/com/silentroom/sdk/
│       ├── api/           # API client (Ktor)
│       ├── model/         # Data models
│       ├── repository/    # Repository layer
│       └── di/            # Koin DI modules
├── androidMain/    # Android-specific implementations
├── iosMain/        # iOS-specific implementations
└── jsMain/         # JavaScript-specific implementations
```

## Dependencies

- Ktor Client 3.0.3 (HTTP & WebSocket)
- Kotlinx Serialization 1.7.3
- Kotlinx Coroutines 1.9.0
- Koin 4.0.0 (Dependency Injection)

## Usage

### Koin Setup
```kotlin
startKoin {
    modules(silentRoomSdkModule("https://your-api-url.com"))
}
```

### Repository Access
```kotlin
val userRepo: UserRepository by inject()
val contactRepo: ContactRepository by inject()
val chatRepo: ChatRepository by inject()
```
