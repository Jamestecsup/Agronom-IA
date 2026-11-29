# Progreso
## Estado actual
- Rama: `israel` (sincronizada con `origin/main` en `7460543`).
- Fase 1 móvil M3 Expressive completada: paleta HCT botánica (claro/oscuro/alto contraste), tipografía base + enfatizada, escala de 10 radios (`ExpressiveCorners`), física de resortes (`ExpressiveMotion`), `AgronomIaTopBar` (`AppBarSmall` 64dp) y `ShortNavigationBar` oficial sin tintes morados.
## Hecho
- Spring sirve la API de usuario y Django la de administración sobre MySQL 8.4 (`agronomia`).
- `App movil` compila `assembleDebug` y aprueba `testDebugUnitTest` tras Fase 1 de rediseño M3 Expressive.
## Siguiente paso
- Fase 2 del rediseño móvil M3 Expressive: `CaptureScreen`, `ResultScreen` y `GardenScreen`.
## Decisiones vigentes
- Spring y Django comparten MySQL 8.4 y cuentas; cambios de dominio van en Flyway.
- En Compose `material3:1.4.0`, `ShortNavigationBar` es API pública; los resortes exactos de `ExpressiveMotionTokens` v0_14_0 se exponen en `Motion.kt` porque `MotionScheme` sigue marcado `internal`.
- Se conservan intactos el modo Alto Contraste (WCAG AAA) y el escalado de fuente de `AccessibilityPreferences`.
## Pendientes y riesgos
- Migrar pantallas internas en Fases 2–4 (`Capture`, `Result`, `Garden`, `Chat`, `Calendar`, `Login`, `Settings`) para retirar colores hexadecimales locales restantes.
- La advertencia de Flyway 11.7.2 sobre MySQL 8.4 persiste sin afectar V1–V3.
## Cómo retomar
Leer `AGENTS.md`, ejecutar `git status --short` y `git log -3 --oneline`, y continuar la fase indicada. [HISTORIAL.md](HISTORIAL.md).
