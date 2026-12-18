<p align="center">
  <img src="docs/banner.png" alt="RivalsSnake" width="100%">
</p>

<p align="center">
  <b>Snake 1 contra 1 en una arena sin paredes.</b><br>
  Come, crece y encierra a tu rival con tu propia cola… antes de que ella te encierre a ti.<br>
  Sin anuncios, sin cuentas y con el código abierto.
</p>

<p align="center">
  <img alt="Android 8+" src="https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/Licencia-GPLv3-blue">
</p>

<p align="center">
  <a href="https://github.com/eljedai/RivalSnake/releases/latest">
    <img src="https://img.shields.io/badge/Descargar-APK-22D3EE?style=for-the-badge" alt="Descargar APK">
  </a>
</p>

https://github.com/user-attachments/assets/488313b5-a6c3-4d92-884f-e92102ae8487

## ¿Qué es RivalsSnake?

RivalsSnake es un juego Android de **snake 360°**, pensado para una mano y partidas de dos o tres minutos. Tú eres **Esmeralda**; tu rival es **Rubí**, controlada por un bot.

La diferencia con el snake clásico es que **no hay paredes y tu propia cola no te mata**. Lo que importa es la cola del rival:

- **Tu cuerpo** puedes atravesarlo cuando quieras. Si Rubí choca contra él, ganas la ronda.
- **El cuerpo de Rubí** es letal: si tu cabeza lo toca, pierdes.
- El objetivo es **cerrar bucles con tu cola** para acorralar a Rubí contra ti.

El campo es un toro: si cruzas un borde, apareces por el lado contrario.

## Capturas

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/inicio.png" width="200"><br><sub><b>Inicio</b><br>Elige dificultad y juega</sub></td>
    <td align="center"><img src="docs/screenshots/partida.png" width="200"><br><sub><b>Partida</b><br>Joystick, comida y frenesí</sub></td>
    <td align="center"><img src="docs/screenshots/resultado.png" width="200"><br><sub><b>Resultado</b><br>Estadísticas y revancha</sub></td>
  </tr>
</table>

## Características

- **Duelo 1 contra 1** en arena toroidal continua, sin rejilla y sin paredes.
- **Joystick flotante**: toca y arrastra en cualquier punto del campo; al soltar, la serpiente sigue recta.
- **Tres dificultades**: Novato, Cazador y Leyenda. El bot tiene tu misma velocidad y giro; cambia su inteligencia, reflejos y la comida disponible.
- **Comida por dificultad**: 4 presas en Novato, 3 en Cazador y solo 1 en Leyenda. La presa dorada da más puntos y crecimiento; en Leyenda sustituye temporalmente a la única presa.
- **Al mejor de 3 rondas**. Si las cabezas chocan o ambas serpientes chocan a la vez, la ronda se repite. Si nadie choca en 60 segundos, gana la serpiente más larga.
- **Música chill rotativa** de 4 temas originales, efectos de sonido, vibración y récords locales por dificultad.
- **Sin anuncios, sin compras y sin cuentas.** La conexión a internet solo se usa para avisar de nuevas versiones en GitHub.

## Cómo se juega

1. **Come** las presas luminosas para crecer. La dorada da más puntos y tamaño.
2. **Cruza tu propia cola** para formar bucles: tu cuerpo es mortal para Rubí, pero no para ti.
3. **Esquiva el cuerpo de Rubí**: si tu cabeza lo toca, pierdes la ronda.
4. **Cierra el cerco**: cuanto más larga seas, más fácil será acorralarla.
5. **Usa los bordes**: cruzar un lado te lleva al opuesto.

## Instalación

Descarga el APK desde [Releases](https://github.com/eljedai/RivalSnake/releases/latest) e instálalo en el móvil. También puedes hacerlo por ADB:

```bash
adb install -r RivalsSnake-1.1.1.apk
```

Requisitos: **Android 8.0 (API 26)** o superior. El APK está firmado con la misma keystore que las versiones anteriores.

## Compilar

Requisitos: JDK 17 o superior y Android SDK 37. El wrapper de Gradle ya está incluido.

```bash
./gradlew :app:testDebugUnitTest   # 38 tests
./gradlew :app:assembleDebug       # APK de debug
./gradlew :app:assembleRelease     # APK firmado (requiere keystore.properties local)
```

`keystore.properties` no se versiona; sin él, el release queda sin firmar.

## Licencia

GPL-3.0. Consulta `LICENSE`.

Desarrollado por **elJedAI** · Betatester: **Brau tecno** · [github.com/eljedai/RivalSnake](https://github.com/eljedai/RivalSnake)
