# Progreso
## Estado actual
- Rama: `israel`.
- Rediseño móvil M3 Expressive (Fases 1–4) completado y verificado en emulador: paleta botánica HCT (claro, oscuro y Alto Contraste WCAG AAA), tipografía base + enfatizada, `ExpressiveCorners`, `ExpressiveMotion`, `AgronomIaTopBar`, `AgronomIaBottomBar` con las 5 pestañas verificadas (`Escáner`, `Chat`, `Mi Jardín`, `Calendario`, `Ajustes`) y las 9 pantallas rediseñadas.
## Hecho
- Spring sirve la API de usuario y Django la de administración sobre MySQL 8.4 (`agronomia`).
- `App movil` compila `assembleDebug`, aprueba `testDebugUnitTest` y verifica por UI Automator las 5 pestañas visibles en `emulator-5554`.
## Siguiente paso
- Por definir por el usuario (revisión visual en emulador o subida a `origin/israel`).
## Decisiones vigentes
- Spring y Django comparten MySQL 8.4 y cuentas; cambios de dominio van en Flyway.
- Se reemplazó `ShortNavigationBar` de `material3:1.4.0` (que ocultaba ítems con 5 destinos) por una barra M3 Expressive determinista (`Row` + `weight(1f)`, píldora `56×32dp` con resorte `fastSpatial`).
## Pendientes y riesgos
- Incorporar WOFF2 latino y auditoría axe/Vitest pendientes en `web-user` (heredados de `main`).
- La advertencia de Flyway 11.7.2 sobre MySQL 8.4 persiste sin afectar V1–V3.
## Cómo retomar
Leer `AGENTS.md`, ejecutar `git status --short` y `git log -3 --oneline`, y tomar la tarea del prompt. [HISTORIAL.md](HISTORIAL.md).
