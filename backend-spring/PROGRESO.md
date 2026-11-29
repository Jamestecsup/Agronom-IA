# Progreso
## Estado actual
- Rama: `israel`.
- Rediseño móvil M3 Expressive (Fases 1–4) completado al 100 %: paleta botánica HCT (claro, oscuro y Alto Contraste WCAG AAA), tipografía base + enfatizada, `ExpressiveCorners`, `ExpressiveMotion`, `AgronomIaTopBar`, `ShortNavigationBar` y todas las pantallas (`Capture`, `Result`, `Garden`, `Chat`, `Calendar`, `SchedulePlanner`, `UserLogin`, `Settings`, `AccountSettings`) más visores de imagen.
## Hecho
- Spring sirve la API de usuario y Django la de administración sobre MySQL 8.4 (`agronomia`).
- `App movil` compila `assembleDebug` y aprueba `test` sin errores ni advertencias, desplegada en emulador.
## Siguiente paso
- Por definir por el usuario (revisión visual final en emulador o subida a `origin/israel` cuando lo indique).
## Decisiones vigentes
- Spring y Django comparten MySQL 8.4 y cuentas; cambios de dominio van en Flyway.
- Toda la capa `com.agronomia.ui.*` usa tokens semánticos M3 Expressive, redondez óptica (`inner = outer - padding`) y jerarquía de botones/pestañas sin alterar `ViewModel`, `Repository` ni contratos HTTP.
## Pendientes y riesgos
- Incorporar WOFF2 latino y auditoría axe/Vitest pendientes en `web-user` (heredados de `main`).
- La advertencia de Flyway 11.7.2 sobre MySQL 8.4 persiste sin afectar V1–V3.
## Cómo retomar
Leer `AGENTS.md`, ejecutar `git status --short` y `git log -3 --oneline`, y tomar la tarea del prompt. [HISTORIAL.md](HISTORIAL.md).
