# Progreso
## Estado actual
- Rama: `israel`.
- Fases 1 y 2 móvil M3 Expressive completadas: tema botánico HCT, tipografía enfatizada, `ExpressiveCorners`, `ExpressiveMotion`, `AgronomIaTopBar`, `ShortNavigationBar`, y rediseño completo de `CaptureScreen`, `ResultScreen` y `GardenScreen`.
## Hecho
- Spring sirve la API de usuario y Django la de administración sobre MySQL 8.4 (`agronomia`).
- `App movil` compila `assembleDebug` y aprueba `testDebugUnitTest` sin advertencias tras Fases 1 y 2.
## Siguiente paso
- Fase 3 del rediseño móvil M3 Expressive: `ChatScreen`, `CalendarScreen` y `SchedulePlannerScreen`.
## Decisiones vigentes
- Spring y Django comparten MySQL 8.4 y cuentas; cambios de dominio van en Flyway.
- Contenedores anidados en móvil aplican redondez óptica (`inner = outer - padding`); acentos por categoría en `ResultScreen` se adaptan automáticamente a modo claro, oscuro y Alto Contraste (WCAG AAA).
- Se conservan intactos `CaptureViewModel`, `ChatViewModel` y los contratos HTTP con Spring.
## Pendientes y riesgos
- Migrar `ChatScreen`, `CalendarScreen`/`SchedulePlannerScreen` (Fase 3) y `UserLoginScreen`/`SettingsScreen`/`AccountSettingsScreen` (Fase 4).
- La advertencia de Flyway 11.7.2 sobre MySQL 8.4 persiste sin afectar V1–V3.
## Cómo retomar
Leer `AGENTS.md`, ejecutar `git status --short` y `git log -3 --oneline`, y continuar la fase indicada. [HISTORIAL.md](HISTORIAL.md).
