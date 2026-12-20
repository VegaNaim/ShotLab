# ShotLab

Aplicación nativa de Android en **Kotlin + Jetpack Compose (Material Design 3)** para simular, analizar por video y estudiar la física de un disparo de balón de fútbol soccer (velocidad, fuerza de impacto, alcance, altura máxima, arrastre aerodinámico y efecto Magnus).

---

## 1. Descripción general

**ShotLab** combina un simulador balístico 2D de precisión con herramientas de análisis de video cuadro a cuadro y visualización científica estilo Tracker, pensadas para usarse de forma rápida e intuitiva en un teléfono Android.

Permite:
- Experimentar en tiempo real cómo afectan la velocidad inicial, el ángulo de tiro, el giro (efecto Magnus), el tiempo de contacto pie-balón y la distancia de la portería.
- Grabar o importar un video real de un disparo, rastrear la posición del balón cuadro por cuadro y convertir píxeles a metros para estimar su velocidad, ángulo y fuerza.
- Inspeccionar la cinemática completa en gráficas interactivas y tablas numéricas exportables a CSV para Excel o Google Sheets.

---

## 2. Características principales

- **Pantalla de inicio minimalista (`HomeScreen`)**:
  - Enfocada en un botón protagonista **"Medir mi tiro"** que abre directamente el asistente de video, con el récord personal actual debajo y accesos secundarios compactos a **Simulador**, **Historial** y **Guía**.
- **Asistente de Video en 3 pasos (`VideoAnalysisScreen`)**:
  - *Paso 1*: Elegir video de galería (`PickVisualMedia`) o grabar directo con cámara, acompañado de una mini-guía visual (celular fijo, de costado y cámara lenta 120/240 fps).
  - *Paso 2*: Calibrar con lenguaje simple (*Toca el balón 0.22 m* o *Toca los postes 7.32 m*).
  - *Paso 3*: Reproducción en cámara lenta (`1x`, `0.5x`, `0.25x`) con **Media3 (ExoPlayer)**, extracción exacta con `MediaMetadataRetriever` y **auto-avance de +1 frame** tras cada toque en el balón, con límite inteligente (banner *"¡Listo, ya tengo suficiente!"* a los 5 puntos y salto automático a los 8).
  - **Tarjeta de resultado protagonista** con velocidad gigante (`km/h`), Potencia (N), Ángulo (°), badge animado *"¡Nuevo récord!"* y **tarjeta vertical `1080×1920` PNG** (`ShareCardGenerator`) lista para historias vía `FileProvider`.
- **Simulador físico RK4 (`SimulatorScreen`)**:
  - Integración Runge-Kutta de 4.º orden (`dt = 0.005 s`) en Kotlin puro.
  - **Presets de un toque** (*Tiro libre*, *Penal*, *Cañonazo*, *Media distancia*) y sección desplegable **"Ajuste fino"** con lenguaje de cancha (*Potencia*, *Efecto*, *Qué tan seco le pegas*).
  - Visualización animada en `TrajectoryCanvas` con cuadrícula 2D, césped, portería reglamentaria (`2.44 m`), estela luminosa, línea fantasma de comparación y badge de resultado (*¡Gol!*, *Por arriba*, *No llegó*, *Poste*).
- **Tablas y Gráficas interactivas (`DataAnalysisScreen`, accesible bajo "Ver datos detallados")**:
  - 5 gráficas nativas en Compose `Canvas`: `y vs x`, `x vs t`, `y vs t`, `v vs t` y `vy vs t`, con comparación superpuesta entre la curva real medida en video y la proyección física RK4.
  - Tabla cinemática con encabezado fijo, columnas alineadas en fuente monoespaciada (`t`, `x`, `y`, `vx`, `vy`, `v`, `ay`), intervalos de muestreo (`0.05 s`, `0.10 s`, `0.20 s`, `Todos`), selección sincronizada con las gráficas y exportación a `.csv` mediante `FileProvider`.
- **Historial y Récords locales (`HistoryScreen`)**:
  - Base de datos local con **Room** que almacena cada disparo, calcula el récord de fuerza/velocidad y permite cargar cualquier tiro previo como línea fantasma en el simulador.
- **Guía rápida integrada (`GuideScreen`)**:
  - Instructivo deslizable en 4 pasos (`HorizontalPager`) mostrado automáticamente la primera vez que se abre la app (persistido en `SharedPreferences`) y accesible desde el ícono de ayuda, con acordeón de fórmulas utilizadas.
- **Experiencia pulida**:
  - Soporte completo para **modo claro deportivo** y **modo oscuro de alto contraste tipo cancha nocturna**.
  - **Splash Screen** adaptativa claro/oscuro (`androidx.core:core-splashscreen`) con logo vectorial en zona segura.
  - **Retroalimentación háptica diferenciada** (`ui/utils/Haptics.kt`) en botones, tarjetas, chips, pestañas, sliders, gráficas y overlay táctil.

---

## 3. Tecnologías y arquitectura

- **Lenguaje**: Kotlin `2.0.21` (100% Kotlin, sin archivos Java).
- **UI**: Jetpack Compose (BOM `2024.12.01`) + Material Design 3 + Material Icons Extended + Edge-to-Edge.
- **Arquitectura**: MVVM con `StateFlow<ShotUiState>` inmutable (`ShotViewModel`).
- **Concurrencia**: Kotlin Coroutines `1.9.0` (física en `Dispatchers.Default`; Room y extracción de cuadros en `Dispatchers.IO`).
- **Navegación**: Navigation Compose `2.8.5`.
- **Persistencia**: Room `2.6.1` (`room-runtime`, `room-ktx`, `room-compiler` vía KSP `2.0.21-1.0.28`).
- **Multimedia**: AndroidX Media3 ExoPlayer `1.5.1` (`media3-exoplayer`, `media3-ui`) + `MediaMetadataRetriever`.
- **Splash Screen**: `androidx.core:core-splashscreen:1.0.1`.
- **Build**: AGP `8.7.3`, Gradle `8.9`, JDK `17`, `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`.

---

## 4. Modelo físico y fórmulas

Constantes del balón reglamentario tamaño 5 definidas en `physics/ShotParameters.kt`:

| Parámetro | Símbolo | Valor |
|---|---|---|
| Masa del balón | $m$ | `0.43 kg` |
| Radio del balón | $R$ | `0.11 m` (diámetro `0.22 m`) |
| Gravedad | $g$ | `9.81 m/s²` |
| Densidad del aire | $\rho$ | `1.225 kg/m³` |
| Coeficiente de arrastre | $C_d$ | `0.25` |
| Altura de la portería | $H_{\text{gol}}$ | `2.44 m` |
| Paso de integración RK4 | $\Delta t_{\text{RK4}}$ | `0.005 s` |

Ecuaciones implementadas en `physics/ShotPhysicsEngine.kt` y `physics/KinematicsRow.kt`:

- **Fuerza promedio de impacto (impulso-momento)**:
  $$F_{\text{prom}} = \frac{m \cdot v_0}{\Delta t_{\text{contacto}}}$$
- **Arrastre aerodinámico cuadrático** (opuesto al vector velocidad):
  $$\vec{F}_d = -\frac{1}{2} \rho C_d A \, v \, \vec{v}, \quad A = \pi R^2$$
- **Efecto Magnus** (perpendicular al vector velocidad, con $C_L = \min(0.45,\; R|\omega|/v)$):
  $$\vec{a}_M = \frac{\frac{1}{2} \rho C_L A v^2}{m} \, \operatorname{sign}(\omega) \left(-\frac{v_y}{v},\; \frac{v_x}{v}\right)$$
- **Integración numérica**: Runge-Kutta de 4.º orden (RK4) con paso fijo `dt = 0.005 s` e interpolación lineal exacta al tocar el suelo ($y = 0$) y al cruzar la distancia de portería.
- **Calibración en video (píxeles → metros)**:
  $$\text{escala} = \frac{L_{\text{ref}}}{\sqrt{(x_{r2} - x_{r1})^2 + (y_{r2} - y_{r1})^2}}$$
  donde $L_{\text{ref}}$ es `0.22 m` (diámetro del balón) o `7.32 m` (ancho de portería).

---

## 5. Estructura del proyecto

```text
ShotLab/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/shotlab/app/
│       │   │   ├── MainActivity.kt
│       │   │   ├── physics/                 # Kotlin puro (cero imports de android.*)
│       │   │   │   ├── GoalOutcome.kt
│       │   │   │   ├── KinematicsRow.kt
│       │   │   │   ├── ShotParameters.kt
│       │   │   │   ├── ShotPhysicsEngine.kt
│       │   │   │   ├── ShotResult.kt
│       │   │   │   └── TrajectoryPoint.kt
│       │   │   ├── data/                    # Persistencia local con Room
│       │   │   │   ├── ShotDao.kt
│       │   │   │   ├── ShotDatabase.kt
│       │   │   │   └── ShotEntity.kt
│       │   │   └── ui/
│       │   │       ├── components/
│       │   │       │   ├── KinematicsChart.kt
│       │   │       │   ├── KinematicsTable.kt
│       │   │       │   ├── ResultStatCard.kt
│       │   │       │   └── TrajectoryCanvas.kt
│       │   │       ├── screens/
│       │   │       │   ├── DataAnalysisScreen.kt
│       │   │       │   ├── GuideScreen.kt
│       │   │       │   ├── HistoryScreen.kt
│       │   │       │   ├── HomeScreen.kt
│       │   │       │   ├── SimulatorScreen.kt
│       │   │       │   └── VideoAnalysisScreen.kt
│       │   │       ├── theme/
│       │   │       │   ├── Color.kt
│       │   │       │   ├── Theme.kt
│       │   │       │   └── Type.kt
│       │   │       ├── utils/
│       │   │       │   ├── Haptics.kt
│       │   │       │   └── ShareCardGenerator.kt
│       │   │       └── viewmodel/
│       │   │           └── ShotViewModel.kt
│       │   └── res/
│       │       ├── drawable/                # Ícono adaptativo + splash claro
│       │       ├── drawable-night/          # Splash oscuro
│       │       ├── mipmap-anydpi-v26/       # ic_launcher / ic_launcher_round
│       │       ├── values/                  # strings.xml, themes.xml
│       │       ├── values-night/            # themes.xml (modo oscuro)
│       │       └── xml/                     # file_paths.xml (FileProvider CSV)
│       └── test/java/com/shotlab/app/physics/
│           ├── KinematicsRowTest.kt
│           └── ShotPhysicsEngineTest.kt
├── gradle/libs.versions.toml
├── build.gradle.kts
├── settings.gradle.kts
├── CHANGELOG.md
└── README.md
```

---

## 6. Cómo compilar e instalar

### Desde Android Studio
1. Abre la carpeta raíz `ShotLab` en **Android Studio** (con JDK 17 / JBR integrado).
2. Ejecuta **File → Sync Project with Gradle Files**.
3. Presiona **Run** para instalar en un dispositivo físico o emulador (Android 8.0+ / API 26+), o usa **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### Desde PowerShell (Windows)
```powershell
.\gradlew.bat assembleDebug
```
Para ejecutar las pruebas unitarias del motor físico y cinemática:
```powershell
.\gradlew.bat testDebugUnitTest
```
El APK generado con versión automática se guarda en:
```text
app\build\outputs\apk\debug\ShotLab-v1.3.0-debug.apk
```

---

## 7. Versionado y novedades

- **Versión actual**: `versionName = "1.3.0"` (`versionCode = 4`), configurada en `app/build.gradle.kts` (`appVersionCode` y `appVersionName`).
- El historial detallado de cambios por versión se mantiene en [CHANGELOG.md](CHANGELOG.md).
