# Changelog

Todos los cambios notables en **ShotLab** se documentarán en este archivo siguiendo [Semantic Versioning](https://semver.org/).

## [1.0.0] - 2026-12-20

### Agregado
- **Simulador físico RK4 (`physics/`)**: Integración Runge-Kutta de 4.º orden (`dt = 0.005 s`) con gravedad, arrastre aerodinámico cuadrático (`v²`), efecto Magnus perpendicular a la velocidad y evaluación de gol contra portería de `2.44 m`.
- **Visualización interactiva (`TrajectoryCanvas`)**: Cuadrícula 2D, césped, portería de referencia, comparación con trayectoria fantasma, animación con estela luminosa y badge de resultado (`¡Gol!`, `Por arriba`, `No llegó`, `Poste`).
- **Análisis de Video estilo Tracker (`VideoAnalysisScreen`)**: Reproducción en cámara lenta con Media3 ExoPlayer (`1x`, `0.5x`, `0.25x`), extracción exacta de cuadros con `MediaMetadataRetriever`, origen `(0,0)` automático en el primer toque, rastreo multipunto cuadro a cuadro y calibración de escala (`0.22 m` balón / `7.32 m` portería).
- **Tablas y Gráficas (`DataAnalysisScreen`)**: Gráficas interactivas nativas en `Canvas` (`y vs x`, `x vs t`, `y vs t`, `v vs t`, `vy vs t`) sincronizadas con la tabla cinemática monoespaciada (`0.05 s`, `0.10 s`, `0.20 s`, `Todos`) y exportación a `.csv` mediante `FileProvider`.
- **Historial local con Room (`data/`)**: Persistencia de disparos, récord máximo, eliminación y carga como trayectoria fantasma.
- **Diseño Material 3 y Marca**: Tema claro deportivo y modo oscuro de alto contraste tipo cancha nocturna, ícono adaptativo profesional con zona segura de `66dp` y diálogo "Acerca de" con la versión instalada.
