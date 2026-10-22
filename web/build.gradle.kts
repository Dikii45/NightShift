// Веб-сборка для Яндекс Игр: Java-код игры переводится в JavaScript с помощью TeaVM (плагин gdx-teavm).
//   ./gradlew :web:gdx_teavm_web_js_run            — собрать и открыть в браузере (http://localhost:8080)
//   ./gradlew :web:gdx_teavm_web_js_release_build  — собрать версию для загрузки, она в web/build/dist/js/release
//   ./gradlew :web:yandexZip                        — то же, упакованное в архив для Яндекс Игр
import org.teavm.gradle.api.OptimizationLevel

plugins {
    id("com.github.xpenatan.gdx-teavm") version "1.6.2"
}

dependencies {
    implementation(project(":core"))
    // шрифт делается из unifont.otf через FreeType: в браузере для этого нужен свой модуль (он же даёт freetype.js)
    implementation("com.github.xpenatan.gdx-teavm:gdx-freetype-web:1.6.2")
}

gdxTeaVM {
    assets(rootProject.file("assets"))

    webDefaults {
        mainClass = "com.nightshift.game.web.WebLauncher"
        htmlTitle = "Ночная смена"
    }

    js {
        optimization = OptimizationLevel.NONE
        obfuscated = false
    }

    js("release") {
        optimization = OptimizationLevel.BALANCED
        obfuscated = true
    }
}

// Свои index.html и yandex.js (из web/webapp) кладём поверх тех, что сделал плагин:
// в них подключается Yandex Games SDK, и игра стартует только после того, как он загрузил облачное сохранение
fun copyYandexFiles(webappDir: File) {
    copy {
        from(file("webapp"))
        into(webappDir)
    }
}
tasks.matching { it.name == "gdx_teavm_web_js_build" }.configureEach {
    doLast { copyYandexFiles(layout.buildDirectory.dir("dist/js/webapp").get().asFile) }
}
tasks.matching { it.name == "gdx_teavm_web_js_release_build" }.configureEach {
    doLast { copyYandexFiles(layout.buildDirectory.dir("dist/js/release/webapp").get().asFile) }
}

// ./gradlew :web:yandexZip — архив для загрузки в консоль разработчика Яндекс Игр: web/build/yandex/NightShift-yandex.zip.
// В корне архива index.html; WEB-INF — служебная папка локального сервера, Яндексу она не нужна
tasks.register<Zip>("yandexZip") {
    group = "nightshift"
    description = "Builds the release web version and packs it for Yandex Games."
    dependsOn("gdx_teavm_web_js_release_build")
    from(layout.buildDirectory.dir("dist/js/release/webapp")) {
        exclude("WEB-INF/**")
    }
    archiveFileName.set("NightShift-yandex.zip")
    destinationDirectory.set(layout.buildDirectory.dir("yandex"))
}
