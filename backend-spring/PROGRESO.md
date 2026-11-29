# Progreso
## Estado actual
- Rama: `israel`.
- Fases 1, 2 y 3 móvil M3 Expressive completadas: tema botánico HCT, navegación expresiva, `CaptureScreen`, `ResultScreen`, `GardenScreen`, `ChatScreen`, `CalendarScreen` y `SchedulePlannerScreen`.
## Hecho
- Spring sirve la API de usuario y Django la de administración sobre MySQL 8.4 (`agronomia`).
- `App movil` compila `assembleDebug` y aprueba `testDebugUnitTest` sin advertencias tras Fases 1–3.
## Siguiente paso
- Fase 4 (cierre del rediseño móvil M3 Expressive): `UserLoginScreen`, `SettingsScreen`, `AccountSettingsScreen` y verificación integral.
## Decisiones vigentes
- Spring y Django comparten MySQL 8.4 y cuentas; cambios de dominio van en Flyway.
- `CalendarScreen` ubica `AgronomIaTopBar` en la cima de la ventana y las Primary Tabs inmediatamente debajo (`navigation.md`), eliminando la doble cabecera heredada.
- Se conservan intactos `ChatViewModel`, `CalendarViewModel`, `WeeklyScheduleViewModel` y los contratos HTTP con Spring y Canvas.
## Pendientes y riesgos
- Completar Fase 4 (`UserLoginScreen`, `SettingsScreen`, `AccountSettingsScreen`) y revisar componentes auxiliares (`ImageViewer`, `BackendImage`) por colores heredados.
- La advertencia de Flyway 11.7.2 sobre MySQL 8.4 persiste sin afectar V1–V3.
## Cómo retomar
Leer `AGENTS.md`, ejecutar `git status --short` y `git log -3 --oneline`, y continuar la fase indicada. [HISTORIAL.md](HISTORIAL.md).
