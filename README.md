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

## CI & Publishing

Three GitHub Actions workflows (`.github/workflows/`):

| Workflow | Trigger | Runner | What it does |
|---|---|---|---|
| `pr.yml` | pull request | Linux | Builds and tests Android + JS + common (iOS targets are skipped off-mac) |
| `snapshot.yml` | push to `dev` | macOS | Publishes `x.y.z-SNAPSHOT` (all targets) to GitHub Packages |
| `release.yml` | tag `v*` (e.g. `v1.2.0`) | macOS | Publishes `1.2.0` to GitHub Packages and creates a GitHub release |

The version comes from the `sdkVersion` Gradle property (`gradle.properties`, snapshot by
default); the release workflow overrides it from the tag. A published release version
cannot be overwritten — a bad release means tagging a new number.

Cutting a release:

```bash
git tag v1.2.0 && git push origin v1.2.0
```

### Consuming the SDK

GitHub Packages requires auth even for reads. Create a personal access token (classic)
with `read:packages`, put it in `~/.gradle/gradle.properties`:

```properties
gpr.user=<github-username>
gpr.key=<token>
```

and add the repository to the consuming app:

```kotlin
repositories {
    maven {
        url = uri("https://maven.pkg.github.com/oleh-liskovych/the-silent-room-sdk")
        credentials {
            username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
            password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
        }
    }
}

dependencies {
    implementation("com.silentroom:the-silent-room-sdk:0.1.0-SNAPSHOT")
}
```

Publishing locally works the same way, but the token needs `write:packages`:

```bash
./gradlew publishAllPublicationsToGitHubPackagesRepository
```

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
