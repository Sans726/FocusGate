# Avisos de terceros

Este documento se limita a componentes de terceros. No concede una licencia al
código, las ilustraciones o la identidad propios de FocusGate.

## Fuentes incluidas

| Recurso | Autoría declarada en el binario | Licencia y comprobación |
| --- | --- | --- |
| `sora_variable.ttf`, versión 2.000 | Copyright 2019 The Sora Project Authors | [SIL OFL 1.1](third_party/fonts/sora-OFL.txt). Binario idéntico al de Google Fonts al verificarlo. |
| `syne_variable.ttf`, versión 2.200 | Copyright 2019 The Syne Project Authors | [SIL OFL 1.1](third_party/fonts/syne-OFL.txt). Binario idéntico al de Google Fonts al verificarlo. |

Se conservaron ambos avisos de copyright embebidos. El archivo de licencia
upstream de Syne declara 2017 y el binario declara 2019; se incluyen los dos,
sin sustituir uno por otro. La OFL permite empaquetar estas fuentes con software
conservando sus avisos y licencia. Las fuentes no fueron modificadas.

La [procedencia y los SHA-256](third_party/fonts/provenance.json) identifican los
archivos revisados. Licencias oficiales consultadas:
[Sora](https://github.com/google/fonts/blob/main/ofl/sora/OFL.txt) y
[Syne](https://github.com/google/fonts/blob/main/ofl/syne/OFL.txt).
Sus avisos y textos íntegros también se empaquetan en
`app/src/main/assets/licenses/` para acompañar al APK.

## Iconografía Android

Parte de los vectores `fg_ic_*.xml` adapta geometría de Google Material Icons:
cuadrícula de apps, persona, notificaciones, reproducción, cierre, accesibilidad,
banco y escudo. Se reconocieron las geometrías de los recursos y se consultaron
los SVG upstream; las adaptaciones cambian coordenadas, agrupación y/o detalles.

Google Material Icons, Copyright Google Inc., se distribuye bajo
[Apache License 2.0](third_party/material-icons/LICENSE.txt).
[Repositorio y licencia oficiales](https://github.com/google/material-design-icons).
La atribución y licencia se incluyen también entre los assets del APK.
Este aviso no atribuye a Google el logotipo, los paisajes ni la Figura de FocusGate.

## Gradle Wrapper

`gradlew`, `gradlew.bat` y `gradle-wrapper.jar` son componentes de Gradle bajo
[Apache License 2.0](third_party/gradle/LICENSE.txt). Se conservaron las cabeceras
y la licencia incluida dentro del JAR.
El [registro de integridad](third_party/gradle/provenance.json) contrasta el JAR
incluido con el checksum oficial del wrapper 9.5.1. El wrapper arranca la
distribución **Gradle 8.10.2** declarada por el proyecto; son versiones distintas
de componentes distintos y no se actualizó la cadena de compilación.

## Dependencias declaradas

Las dependencias se resuelven desde Google Maven y Maven Central; sus binarios
y cachés no se versionan aquí. El proyecto declara AndroidX/Compose, Kotlin,
Kotlin Coroutines y Coil (Apache 2.0), además de JUnit 4 (EPL 1.0) y sus
dependencias de prueba. Cada componente conserva su licencia propia:
[AndroidX](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:LICENSE.txt),
[Kotlin](https://github.com/JetBrains/kotlin/blob/master/license/LICENSE.txt),
[Coroutines](https://github.com/Kotlin/kotlinx.coroutines/blob/master/LICENSE.txt),
[Coil](https://github.com/coil-kt/coil/blob/main/LICENSE.txt) y
[JUnit 4](https://github.com/junit-team/junit4/blob/main/LICENSE-junit.txt).

Los únicos binarios de recursos de la aplicación exportados desde la base son
Sora y Syne. Los PNG de documentación son recortes de capturas del proyecto;
su [procedencia](docs/visuals.md) está registrada. No se añadió fotografía,
textura, música o ilustración externa para esta presentación.
