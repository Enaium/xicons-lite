# Repository Notes

This file is for maintainers and coding agents. User-facing documentation lives
in `README.md`.

## Layout

- `lite-gradle-plugin/` — included Gradle build for the `cn.enaium.xicons` plugin.
- `lite-core/` — `XIcon` marker and `@UseXIcons` annotation (KMP).
- `lite-swing/`, `lite-jfx/` — Swing/JavaFX `PathIcon` primitives.
- `lite-imgui/` — ImGui KMP `Icon`/`IconData`/`IconMesh` primitives.
- `icon-packs/lite-icons-*` — fourteen compile-only icon pack modules. Each
  generates marker interfaces and a catalog zip with a `catalog` classifier.
- `samples/config/` — scheme 1: direct generation from configured SVG folders.
- `samples/annotation/` — scheme 2: generation from `@UseXIcons` and compile-only
  packs. Both samples contain per-framework subprojects: `compose`, `compencil`,
  `imgui`, `swing` and `jfx`.
- `buildSrc/` — repository build logic: `syncIconSources` (the `@sicons`,
  Remix and extra npm packs) and `syncIntellijIcons` tasks.
- `gradle/libs.versions.toml` — versions and catalog aliases.

Each framework is a separate Gradle subproject so framework-specific targets
and compiler plugins do not constrain each other:

- `compose` — Kotlin Multiplatform for JVM, JS, WasmJS, iOS arm64/simulator and
  macOS arm64.
- `compencil` — Kotlin Multiplatform for JVM, JS, WasmJS and supported iOS,
  macOS, tvOS, watchOS, Linux, Windows and Android Native targets.
- `imgui` — Kotlin Multiplatform for JVM, WasmJS and supported native targets
  (no JS target).
- `swing`, `jfx` — JVM previews using their corresponding primitives.

The annotation modules keep `AppIcons` in each framework subproject so the
compile-only packs and `@UseXIcons` generator run in the same target context as
their consumer. JavaFX dependencies are added only to the `jfx` subprojects.

## Requirements

- Gradle 9.9.3, Kotlin 2.4.21.
- JDK 17+ to run Gradle.
- ImGui JVM target requires JDK 21+.
- JavaFX 27 samples and registrations use JDK 25.
- `bun` is required only by the repository's icon sync task.

## Build and samples

```bash
./gradlew help
./gradlew :samples:config:compose:jvmMainClasses
./gradlew :samples:annotation:compose:jvmMainClasses
./gradlew :samples:config:compose:compileKotlinJs \
    :samples:config:compose:compileKotlinWasmJs \
    :samples:config:compose:compileKotlinIosArm64 \
    :samples:config:compose:compileKotlinMacosArm64

./gradlew :samples:config:compose:jvmRun
./gradlew :samples:config:swing:jvmRun
./gradlew :samples:config:jfx:jvmRun
./gradlew :samples:config:imgui:jvmRun
./gradlew :samples:config:compencil:jvmRun

./gradlew :samples:annotation:compose:jvmRun
./gradlew :samples:annotation:swing:jvmRun
./gradlew :samples:annotation:jfx:jvmRun
./gradlew :samples:annotation:imgui:jvmRun
./gradlew :samples:annotation:compencil:jvmRun
```

The ImGui sample accepts a frame limit for smoke tests:

```bash
./gradlew :samples:config:imgui:jvmRun --args="--frames 2"
```

The samples use JDK 25 toolchains. Compose/Swing/JavaFX/ImGui/Compencil are all
compiled with their corresponding plugins. The Compose macOS target is enabled
through `org.jetbrains.compose.experimental.macos.enabled` in
`gradle.properties`; ImGui and Compencil run tasks add
`--enable-native-access=ALL-UNNAMED` and `-XstartOnFirstThread` on macOS.
Every module exposes `jvmRun`; KMP framework modules also expose `nativeRun`,
which runs the linked macOS arm64 executable. Parent aliases such as
`:samples:config:runCompose` delegate to the framework subproject's `jvmRun`
task. Non-JVM targets remain compile-only except the macOS native preview:

```bash
./gradlew :samples:config:compose:nativeRun
./gradlew :samples:annotation:imgui:nativeRun
``` Kotlin marks `macosX64`, `tvosX64` and `watchosX64` as
deprecated targets, but they remain configured to cover published variants.

## Generation internals

The single plugin reads `xicons`:

- Framework blocks: `swing`, `jfx`, `compose`, `imgui`, `compencil`.
- Each library name becomes a sub-package. Compose/Compencil also create
  `<Name>Icons` collection objects.
- Style suffixes are moved into nested objects for Compose/Compencil.
- ImGui icons are top-level `Icon` values and are tessellated at generation time.
- Duplicate generated names fail the build.

Task names:

- `generateXicons` — all configured framework libraries, packs and annotations.
- `generateXiconsSwing` / `generateXiconsJfx` / `generateXiconsCompose` /
  `generateXiconsImgui` / `generateXiconsCompencil` — one framework.
- `generateXicons<Framework><Library>` — one library.
- `generateXiconsPack` — pack interfaces and catalog zip.
- `generateXiconsAnnotated<Framework>` — one annotation framework.
- `generateXiconsAnnotated` — all selected annotation frameworks.

Outputs:

- Direct sources: `build/generated/xicons/<framework>/<library>`.
- Pack sources: `build/generated/xicons/pack/kotlin`.
- Annotation sources: `build/generated/xicons/annotated/<framework>/kotlin`.
- Pack catalog: `build/xicons/<project>-<version>-catalog.zip`.

Annotation mode supports multiple frameworks per project. Generated extension
properties live in `<annotated-object-package>.<framework>` so signatures do not
clash. The pack-catalog wiring avoids resolving configurations during
configuration time and handles project dependencies and published packs whose
coordinates are `cn.enaium.xicons:lite-icons-*`. Other published coordinates
must be wired as project dependencies (or the convention extended) because the
plugin does not resolve arbitrary `catalog` classifiers.

## Icon sources

All demo icon SVGs are generated under `build/` and are not tracked by git.

```bash
./gradlew syncIconSources
./gradlew syncIntellijIcons
./gradlew syncAllIconSources
```

- `syncIconSources` installs pinned `@sicons`, `remixicon`, Phosphor, Hugeicons,
  Lucide and Heroicons packages with bun, then copies SVGs to
  `build/icon-sources/<pack>/`. Remix and the extra packs are flattened to
  PascalCase names; Phosphor styles and Heroicons sizes get style suffixes.
- `syncIntellijIcons` downloads the JetBrains gallery to
  `build/intellij-icons/` as one flat set. Lite intentionally keeps IntelliJ in
  a single pack instead of letter-group modules.
- Pack modules depend on the corresponding sync task.

The small fixtures in `samples/config/icons/` are committed and are only for
the folder-based sample. They keep their upstream licenses.

## Publishing

Libraries and icon packs use Vanniktech Maven Publish 0.37.0. The configuration
is centralized in the root `build.gradle.kts` via
`MavenPublishBaseExtension`: Maven Central with automatic release, signing, POM
metadata, and coordinates.

The plugin project is an included build and configures both:

- `com.gradle.plugin-publish` 2.2.1 for the Gradle Plugin Portal.
- Vanniktech `GradlePublishPlugin` for Maven Central publication of `pluginMaven`
  and its marker publication.

Local publishing:

```bash
./gradlew publishToMavenLocal
./gradlew -p lite-gradle-plugin publishToMavenLocal
```

Maven Central:

```bash
./gradlew publishToMavenCentral
./gradlew -p lite-gradle-plugin publishToMavenCentral
```

Plugin Portal:

```bash
./gradlew -p lite-gradle-plugin publishPlugins
```

Credentials/properties:

- `mavenCentralUsername` / `mavenCentralPassword`
- `signingInMemoryKey`, optional `signingInMemoryKeyId` and
  `signingInMemoryKeyPassword`
- `gradle.publish.key` / `gradle.publish.secret`, or `GRADLE_PUBLISH_KEY` /
  `GRADLE_PUBLISH_SECRET`

Maven Central properties may also be supplied through environment variables
prefixed with `ORG_GRADLE_PROJECT_`.

Before a release, keep the version aligned in:

- `build.gradle.kts` (`allprojects.version`)
- `lite-gradle-plugin/build.gradle.kts` (`version`)
- `gradle/libs.versions.toml` (`xicons`)
- version strings in `README.md` examples
