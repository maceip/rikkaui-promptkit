# rikkaui-promptkit

Unified **Kotlin Multiplatform (KMP) + Compose Multiplatform** UI library combining:

- **`:foundation`** (`zed.rainxch.rikkaui.foundation.*`) — RikkaUI theme tokens, color palettes, typography, shapes, spacing, motion, elevation, liquid glass material scale (`RikkaGlass`), and atmospheric backdrop scenery (`RikkaScenery`).
- **`:components`** (`zed.rainxch.rikkaui.components.*`) — 43+ foundation-only Compose Multiplatform components, pure `ImageVector` `RikkaIcons`, cross-platform Liquid Glass primitives (`GlassContainer`, `GlassSurface`, `GlassCard`, `GlassButton`, `GlassIconButton`, `GlassChip`, `GlassPanel`, `GlassStyle`, `GlassLensPolicy`, `GlassScenery`, `GlassNavigationBar`), and `VoiceOrb`.
- **`:promptkit`** (`build.secure.rikkaui.promptkit.*`) — Complete multiplatform AI chat & agent UI primitives (`ChatContainer`, `ChatSession`, `PromptInput`, `PromptSuggestion`, `Message`, `Markdown`, `CodeBlock`, `JSXPreview`, `PromptTerminal`, `ResponseStream`, `Reasoning`, `Steps`, `ChainOfThought`, `Tool`, `Source`, `SystemMessage`, `ThinkingBar`, `FeedbackBar`, `Loaders`, `FileUpload`, `ConversationBlocks`, `PromptBlocks`) bound directly onto `RikkaTheme`.

**Zero Material 3 dependency** anywhere in the library (`androidx.compose.material3` and `org.jetbrains.compose.material3` are not used).

## Targets & Toolchain

- **Targets:** Android (`minSdk = 28`, `compileSdk = 37.1`, `JVM 11`), Desktop JVM (`jvm()`), iOS (`iosArm64()`, `iosSimulatorArm64()`).
- **Toolchain:** Gradle `9.9.3`, Kotlin `2.5.0`, Compose Multiplatform `1.13.0`, AGP `9.3.1`, Coroutines `1.11.0`, Serialization `1.13.0`.

## Coordinates

```kotlin
// Maven coordinates (mavenLocal or GitHub Packages)
implementation("build.secure.rikkaui:foundation:0.4.0-kmp")
implementation("build.secure.rikkaui:components:0.4.0-kmp")
implementation("build.secure.rikkaui:promptkit:0.4.0-kmp")
```

Or consume locally as a Gradle composite build in `settings.gradle.kts`:

```kotlin
includeBuild("../rikkaui-promptkit")
```

## Verification

```sh
./gradlew :foundation:compileKotlinJvm :components:compileKotlinJvm :promptkit:compileKotlinJvm
./gradlew :foundation:compileAndroidMain :components:compileAndroidMain :promptkit:compileAndroidMain
./gradlew :foundation:compileKotlinIosArm64 :components:compileKotlinIosArm64 :promptkit:compileKotlinIosArm64
./gradlew :promptkit:jvmTest
./gradlew publishToMavenLocal
```

## License

Licensed under the Apache License, Version 2.0. The `:promptkit` module includes code adapted from `shadcn-multiplatform` / `prompt-kit` under the MIT License; see [LICENSE](LICENSE) for full notices.
