# XIcons Lite

XIcons Lite is a Gradle plugin that generates icon source code from SVG files at
build time. Runtime artifacts contain only the primitives generated code needs;
no icon data is bundled.

- Plugin ID: `cn.enaium.xicons`
- Version: `1.0.1`

## Requirements

- Gradle 9.9.3
- Kotlin 2.4.21 for Kotlin targets
- JDK 17+ to run Gradle
- `lite-imgui` JVM requires JDK 21+; JavaFX 27 requires JDK 25+
- Kotlin plugin for Compose, Compencil, ImGui, icon packs and `@UseXIcons`
  (Java-only Swing/JavaFX projects do not need it)
- Each SVG pack keeps its own upstream license

## Artifacts

| Usage | Artifact |
| --- | --- |
| Swing | `cn.enaium.xicons:lite-swing:1.0.1` |
| JavaFX | `cn.enaium.xicons:lite-jfx:1.0.1` |
| ImGui KMP | `cn.enaium.xicons:lite-imgui:1.0.1` |
| `@UseXIcons` runtime | `cn.enaium.xicons:lite-core:1.0.1` |
| Compose / Compencil | No XIcons runtime dependency |
| Compile-only icon packs | `cn.enaium.xicons:lite-icons-<set>:1.0.1` |

Available icon pack sets: `antd`, `carbon`, `fa`, `fluent`, `heroicons`,
`hugeicons`, `ionicons4`, `ionicons5`, `lucide`, `material`, `phosphor`,
`remix`, `tabler`, `intellij`.

## Swing

```kotlin
plugins {
    java
    id("cn.enaium.xicons") version "1.0.1"
}

dependencies {
    implementation("cn.enaium.xicons:lite-swing:1.0.1")
}

xicons {
    swing {
        packageName.set("com.example.icons")
        libraries {
            create("fluent") {
                from("icons/fluent")
            }
        }
    }
}
```

`icons/fluent/AnimalDog24Filled.svg` generates
`com.example.icons.fluent.AnimalDog24Filled`:

```java
new com.example.icons.fluent.AnimalDog24Filled();
```

Generated icons are `javax.swing.Icon` instances with mutable width, height and
color.

## JavaFX

```kotlin
plugins {
    java
    id("org.openjfx.javafxplugin") version "0.1.0"
    id("cn.enaium.xicons") version "1.0.1"
}

javafx {
    version = "27.0.1"
    modules("javafx.controls")
}

dependencies {
    implementation("cn.enaium.xicons:lite-jfx:1.0.1")
}

xicons {
    jfx {
        packageName.set("com.example.icons")
        libraries {
            create("fluent") {
                from("icons/fluent")
            }
        }
    }
}
```

JavaFX is platform-specific and is not published transitively:

```java
new javafx.scene.control.Label("Dog", new com.example.icons.fluent.AnimalDog24Filled());
```

## Compose

```kotlin
plugins {
    kotlin("multiplatform") version "2.4.21"
    id("org.jetbrains.compose") version "1.12.2"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"
    id("cn.enaium.xicons") version "1.0.1"
}

dependencies {
    implementation(compose.runtime)
    implementation(compose.foundation)
    implementation(compose.ui)
}

xicons {
    compose {
        packageName.set("com.example.icons")
        libraries {
            create("fluent") {
                from("icons/fluent")
            }
        }
    }
}
```

```kotlin
import com.example.icons.FluentIcons
import com.example.icons.fluent.AnimalDog24

Icon(FluentIcons.Filled.AnimalDog24, contentDescription = null)
```

Generated Compose icons are `ImageVector` extension properties grouped by style.
No XIcons runtime dependency is required; only Compose itself.

## ImGui KMP

```kotlin
plugins {
    kotlin("multiplatform") version "2.4.21"
    id("cn.enaium.xicons") version "1.0.1"
}

kotlin {
    jvmToolchain(21)
    jvm()
    sourceSets {
        commonMain.dependencies {
            implementation("cn.enaium.xicons:lite-imgui:1.0.1")
        }
    }
}

xicons {
    imgui {
        packageName.set("com.example.icons")
        libraries {
            create("fluent") {
                from("icons/fluent")
            }
        }
    }
}
```

```kotlin
import cn.enaium.imgui.ImVec2
import cn.enaium.xicons.imgui.drawCentered
import com.example.icons.fluent.AnimalDog24Filled

AnimalDog24Filled.draw()
AnimalDog24Filled.draw(ImVec2(x, y), 32f)
AnimalDog24Filled.drawCentered(ImVec2(cx, cy), 32f)
```

Every SVG becomes a top-level `Icon` value. Drawing requires an active ImGui
frame and draw list.

## Compencil

```kotlin
plugins {
    kotlin("multiplatform") version "2.4.21"
    id("cn.enaium.compencil.compiler") version "0.1.1"
    id("cn.enaium.xicons") version "1.0.1"
}

kotlin {
    jvmToolchain(21)
    jvm()
    sourceSets {
        commonMain.dependencies {
            implementation("cn.enaium.compencil:graphics:0.1.1")
            implementation("cn.enaium.compencil:foundation:0.1.1")
            implementation("cn.enaium.compencil:material3:0.1.1")
        }
    }
}

xicons {
    compencil {
        packageName.set("com.example.icons")
        libraries {
            create("fluent") {
                from("icons/fluent")
            }
        }
    }
}
```

```kotlin
import cn.enaium.compencil.foundation.Icon
import com.example.icons.FluentIcons
import com.example.icons.fluent.AnimalDog24

Icon(FluentIcons.Filled.AnimalDog24, contentDescription = null)
```

Generated Compencil icons use `cn.enaium.compencil.graphics.ImageVector` and
need no XIcons runtime dependency.

## Compile-only icon packs and `@UseXIcons`

A pack contains compile-time marker interfaces plus a catalog zip. Consumers add
the pack as `compileOnly`; pack interfaces are not present at runtime.

```kotlin
plugins {
    kotlin("multiplatform") version "2.4.21"
    id("cn.enaium.xicons") version "1.0.1"
}

dependencies {
    implementation("cn.enaium.xicons:lite-core:1.0.1")
    compileOnly("cn.enaium.xicons:lite-icons-fluent:1.0.1")
}

xicons {
    useXIcons {
        compose()
        // Add compencil(), imgui(), swing() or jfx() as needed.
    }
}
```

```kotlin
package com.example.app

import cn.enaium.xicons.UseXIcons
import cn.enaium.xicons.icons.fluent.Add24Regular

@UseXIcons(Add24Regular::class)
object AppIcons
```

Generated extension properties live in `<annotated-package>.<framework>`:

| Framework | Generated package | Type of `AppIcons.Add24Regular` |
| --- | --- | --- |
| Compose | `com.example.app.compose` | `ImageVector` |
| Compencil | `com.example.app.compencil` | `ImageVector` |
| ImGui | `com.example.app.imgui` | `cn.enaium.xicons.imgui.Icon` |
| Swing | `com.example.app.swing` | `PathIcon` |
| JavaFX | `com.example.app.jfx` | `PathIcon` |

```kotlin
import com.example.app.AppIcons
import com.example.app.compose.Add24Regular

val icon = AppIcons.Add24Regular
```

- Select one or more frameworks in `useXIcons`; each gets its own package.
- Compose, Compencil and ImGui work in KMP `commonMain` or Kotlin JVM/Android
  `main`. Swing and JavaFX require Kotlin JVM/Android `main` and an
  implementation dependency on `lite-swing` or `lite-jfx`. Add the framework
  plugins and dependencies shown in the sections above for every selected
  framework.
- Generated code only depends on `lite-core` and the selected framework runtime;
  the compile-only pack is not needed at runtime.
- Custom packs can be generated with `xicons.pack { packageName.set(...); from(...) }`
  and published as compile-only artifacts. Published packs are auto-detected
  for `cn.enaium.xicons:lite-icons-*` coordinates; other coordinates can be
  wired as project dependencies.

## Icon sources

XIcons Lite does not download or bundle icons. Add the SVG files you want to your
project and point the generator or pack at them. The `@sicons` npm packages, `remixicon`, `@phosphor-icons/core`,
`@hugeicons/static`, `lucide-static`, `heroicons` and the
[JetBrains IntelliJ icon gallery](https://intellij-icons.jetbrains.design)
are common sources; verify each pack's license before shipping.

## Examples

The `samples/` directory contains `config` (SVG folders) and `annotation`
(`@UseXIcons`) examples for all five frameworks. Each framework is a separate
subproject: Compose, Compencil and ImGui are Kotlin Multiplatform and target
the platforms their artifacts support; Swing and JavaFX previews are JVM-only.

```bash
./gradlew :samples:config:compose:jvmRun
./gradlew :samples:annotation:imgui:jvmRun
```

Use the `swing`, `jfx`, `imgui` or `compencil` subproject's `jvmRun` task for
the other JVM previews, or `nativeRun` for the macOS native preview of a KMP
framework module.
