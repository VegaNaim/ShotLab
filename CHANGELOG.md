# Changelog

Todos los cambios notables en **ShotLab** se documentarán en este archivo siguiendo [Semantic Versioning](https://semver.org/).

## [1.2.0] - 2026-12-20

### Agregado
- **Guía rápida interactiva (`GuideScreen`)**: Instructivo deslizable en 4 pasos (`HorizontalPager`) con indicadores de página, respuesta háptica al cambiar de paso, acordeón desplegable de **Fórmulas utilizadas**, apertura automática en el primer arranque (persistida en `SharedPreferences`) y acceso desde el botón de ayuda en `SimulatorScreen` y `VideoAnalysisScreen`.
- **Retroalimentación háptica diferenciada (`ui/utils/Haptics.kt`)**: Pulsos táctiles en botones, iconos de `TopAppBar`, tarjetas interactivas (`ResultStatCard`, `HistoryScreen`), `FilterChip`, pestañas `PrimaryTabRow`, filas de `KinematicsTable`, sliders con control de frecuencia (`sliderTick`) y confirmación en el overlay de video y `KinematicsChart`, respetando los ajustes del sistema sin APIs deprecadas.
- **Pantalla de inicio (Splash Screen) adaptativa claro/oscuro**: Integración de `androidx.core:core-splashscreen` con `Theme.ShotLab.Starting` en `values/themes.xml` (`#F4F8F5`) y `values-night/themes.xml` (`#070D11`), logo vectorial `ic_splash_logo` adaptado a ambos modos dentro de la zona segura y llamada a `installSplashScreen()` en `MainActivity` sin retardos artificiales.
- **Documentación del proyecto (`README.md`)**: Guía completa en español con características, arquitectura, fórmulas físicas, estructura real de paquetes e instrucciones de compilación.

## [1.1.0] - 2026-12-20

### Agregado
- **Módulo de Tablas y Gráficas estilo Tracker (`DataAnalysisScreen`, `KinematicsChart`, `KinematicsTable`)**: Gráficas interactivas en `Canvas` nativo (`y vs x`, `x vs t`, `y vs t`, `v vs t`, `vy vs t`) sincronizadas con la tabla cinemática monoespaciada (`0.05 s`, `0.10 s`, `0.20 s`, `Todos`) y exportación a `.csv` mediante `FileProvider`.
- **Rastreo multipunto en Análisis de Video**: Fijado automático del origen `(0,0)` en el primer toque del balón, captura de múltiples cuadros consecutivos y comparación directa entre la curva real medida y la proyección física RK4.
- **Ícono adaptativo profesional**: Fondo tipo cancha nocturna (`ic_launcher_background.xml`), balón estilizado con estela luminosa respetando la zona segura de `66dp` (`ic_launcher_foreground.xml`) y soporte `monochrome`.
- **Versionado y diálogo "Acerca de"**: Botón discreto de información en la barra superior mostrando `BuildConfig.VERSION_NAME` y `BuildConfig.VERSION_CODE`, más renombrado automático del APK (`ShotLab-v1.1.0-debug.apk` / `ShotLab-v1.1.0-release.apk`).

## [1.0.0] - 2026-12-20

### Agregado
- **Simulador físico RK4 (`physics/`)**: Integración Runge-Kutta de 4.º orden (`dt = 0.005 s`) con gravedad, arrastre aerodinámico cuadrático (`v²`), efecto Magnus perpendicular a la velocidad y evaluación de gol contra portería de `2.44 m`.
- **Visualización interactiva (`TrajectoryCanvas`)**: Cuadrícula 2D, césped, portería de referencia, comparación con trayectoria fantasma, animación con estela luminosa y badge de resultado (`¡Gol!`, `Por arriba`, `No llegó`, `Poste`).
- **Análisis de Video base (`VideoAnalysisScreen`)**: Reproducción en cámara lenta con Media3 ExoPlayer (`1x`, `0.5x`, `0.25x`), extracción exacta de cuadros con `MediaMetadataRetriever` y calibración de escala (`0.22 m` balón / `7.32 m` portería).
- **Historial local con Room (`data/`)**: Persistencia de disparos, récord máximo, eliminación y carga como trayectoria fantasma.
- **Diseño Material 3**: Tema claro deportivo y modo oscuro de alto contraste tipo cancha nocturna.
