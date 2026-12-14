# Progreso
## Estado actual
- Rama de trabajo: `main`; el panel de administración ya incorpora dashboard, auditoría de cuentas y exportación CSV.
- App móvil (Android): Jardín ofrece filtros por fotos y vista cuadrícula/lista; Calendario tiene horario semanal, Plan de cuidados y Tareas Canvas, con el día actual destacado.
- Barra inferior móvil: el destino activo usa esquinas suaves y texto con contraste; su máscara y ripple ya no recortan etiquetas largas como “Calendario”.
- Calendario móvil: los botones “Cambiar horario” y “Exportar PDF” mantienen sus etiquetas en una línea con espaciado compacto y altura suficiente.
- Plan de cuidados requiere y filtra una planta por generación; propuestas con cruces de clases de Tecsup permanecen visibles y ofrecen dos horas libres según clases y riegos existentes. Guardado valida colisiones y los planes sobreviven al importar horario.
- Ajustes incorpora navegación rápida, proveedores IA en tarjetas compactas, formulario/presets desplegables y privacidad por planta con acciones destructivas diferenciadas.
- Android usa el logo SVG de Agronom-IA de la web como identidad renovada de la app.
- Android usa `10.0.2.2:8081` en emulador; para teléfono físico requiere IP LAN del equipo, y Spring dev escucha en `0.0.0.0`.
- Backend Spring: web y móvil resuelven igual: proveedor propio seleccionado o proveedor del sistema; `X-Client: mobile` solo identifica el origen y no fuerza proveedor ni fallback.
- Si no hay proveedor IA seleccionable ni proveedor del sistema configurado, Spring responde 503 con `Falta configurar un proveedor de IA en Ajustes.`
- Identificación usa clave Pl@ntNet propia y, si falta, la del sistema; clave ausente o inválida genera mensaje explícito sin exponer el secreto.
- Qwen local Tecsup usa `/api/v1` y el modelo FP8; bases raíz, `/api` y `/v1` se normalizan solo para ese host. Otros proveedores y Gemini no cambian.
- Web-user sin cambios en este flujo.
- Documentación: README raíz incluye diagramas Mermaid de arquitectura, MER y Gantt estimado.
- Web-admin: dashboard muestra estado de conexión, identificaciones recientes y exportación CSV alineada debajo del banner.
- Web-admin: conserva historial de cambios de rol/estado, protege al último administrador y exporta estadísticas e identificaciones filtradas en CSV.
- Exportaciones CSV: la de identificaciones se sirve en streaming (no carga toda la tabla en memoria) y ambas escapan fórmulas que empiezan por = + - @, tab o CR.
- Web-user: la clave de Pl@ntNet es obligatoria para identificar; Ajustes permite guardar la propia (cifrada, solo sufijo), probarla contra Pl@ntNet y recurrir a `PLANTNET_API_KEY` si no hay propia.
- Web-user: categorías de la ficha usan iconos SVG y términos del glosario con fondo/contraste visibles también en modo oscuro.
- Web-user: sección de chat rediseñada (lista lateral de conversaciones, cabecera con avatar, burbujas con avatar, composer compacto y estado vacío con sugerencias).
- Web-user: escáner rediseñado (hero/guía, pasos, dropzone, chips de órgano con icono, acciones y progreso); header con logo SVG y perfil de usuario (avatar, rol, salir).
- Logo SVG aplicado en web-user/web-admin; su marca se refleja en cabecera, pantalla inicial y launcher Android adaptable.
- Web-user/Ajustes: cuatro borrados confirmados (chat o planta seleccionada, todos los chats o todas las plantas); borrar plantas incluye ficha, fotos, chat y tareas.
- Web-user/Ajustes rediseñados: hero con navegación de secciones, tarjetas jerárquicas, iconos SVG, estados de credencial/proveedor y zona de privacidad agrupada; responsivo y sin pérdida de funciones.
- Spring: pistas de candidatas activadas por defecto y agrupadas según el límite de salida del proveedor; un lote fallido deja las candidatas sin pista y solo registra el tipo de error.
- Pruebas: Spring completo 63 OK/1 omitida, Django 6 OK y build de web-admin/web-user OK.
## Hecho
- Spring sirve API de usuario y Django la de administracion.
- Flyway aplico V2 y V3 en MySQL 8.4 descartable.
- Se agrego `MobileAiClientFilter/Context` y `AiProviderResolver` con fallback Qwen->Gemini nativo para movil.
- App movil: removidos `AiProvidersSection`, `AiSettingsViewModel`, DTOs/endpoints relacionados; `SettingsScreen` ajustada.
- Compilacion Spring: `mvnw -q -DskipTests compile` OK.
## Siguiente paso
Definir por el usuario.
## Decisiones vigentes
- Spring y Django comparten MySQL 8.4 y cuentas; no hay puente HTTP entre backends.
- Django conserva `auth_*` y `django_*`; cambios de dominio en Flyway.
- Para clientes con `X-Client: mobile`, IA fija Qwen+Gemini nativo; web sigue con proveedor propio activo o sistema.
- Pruebas usan dobles y no hacen llamadas externas sin autorizacion.
## Pendientes y riesgos
- Probar en dispositivo/emulador con backend alcanzando Gemini (Qwen no accesible fuera del instituto).
- Incorpora WOFF2 latino y OFL desde fuente verificable (pendiente previo).
- Vitest/Testing Library/jest-axe/ESLint y auditoria WCAG pendientes (previo).
- Flyway 11.7.2 advertencia MySQL 8.4 persiste; V2/V3 probadas en 8.4.
- Django 4.2 sin soporte de seguridad; actualizar antes de demo.
## Como retomar
Leer `AGENTS.md`, `git status --short`, `git log -3 --oneline`, tomar tarea del prompt. `HISTORIAL.md` solo si hace falta.
