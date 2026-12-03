# 📜 Skroll

[![](https://git.karmakrafts.dev/kk/karbide/badges/master/pipeline.svg)](https://git.karmakrafts.dev/kk/karbide/-/pipelines)
[![](https://img.shields.io/badge/documentation-black?logo=kotlin)](https://docs.karmakrafts.dev/karbide-core)

![](https://img.shields.io/badge/-JVM-blue?logo=kotlin&labelColor=black)
![](https://img.shields.io/badge/-Android-green?logo=kotlin&labelColor=black)
![](https://img.shields.io/badge/-Native-lightgray?logo=kotlin&labelColor=black)
![](https://img.shields.io/badge/-JS-gold?logo=kotlin&labelColor=black)
![](https://img.shields.io/badge/-WASM/JS-orange?logo=kotlin&labelColor=black)
![](https://img.shields.io/badge/-WASM/WASI-purple?logo=kotlin&labelColor=black)

| Release | Kotlin |
|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------|
| [![](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Frepo.maven.apache.org%2Fmaven2%2Fdev%2Fkarmakrafts%2Fskroll%2Fskroll-api%2Fmaven-metadata.xml)](https://git.karmakrafts.dev/kk/karbide/-/packages) | [![](https://img.shields.io/badge/2.5.0-blue?logo=kotlin&label=kotlin)](https://kotlinlang.org/) |
| [![](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Fcentral.sonatype.com%2Frepository%2Fmaven-snapshots%2Fdev%2Fkarmakrafts%2Fskroll%2Fskroll-api%2Fmaven-metadata.xml)](https://git.karmakrafts.dev/kk/karbide/-/packages) | [![](https://img.shields.io/badge/2.5.0-blue?logo=kotlin&label=kotlin)](https://kotlinlang.org/) |

A lightweight logging facade and rich implementation for Kotlin Multiplatform.  
The official spiritual successor to the Lognity project.

### How to use it

First, add the official Maven Central repository to your settings.gradle.kts:

```kotlin
dependencyResolutionManagement {
    repositories {
        maven("https://central.sonatype.com/repository/maven-snapshots")
        mavenCentral()
    }
}
```

Then add a dependency on the library in your root buildscript:

```kotlin
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation("dev.karmakrafts.skroll:skroll-api:<version>")
                implementation("dev.karmakrafts.skroll:skroll-core:<version>")
            }
        }
    }
}
```

Or, if you are only using Kotlin/JVM, add it to your top-level dependencies block instead.