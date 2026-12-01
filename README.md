# Agronom-IA

Agronom-IA identifica plantas con Pl@ntNet y genera fichas orientativas de cuidado con IA. El usuario puede guardar identificaciones, chatear sobre una planta y planificar cuidados alrededor de su horario.

| Cliente | Backend local | API |
|---|---|---|
| Android y React de usuario (5174) | Spring Boot (8081) | `/agronomia-api/api/` |
| React de administración (5173) | Django (8000) | `/api/admin/` |
| Ambos backends | MySQL Server 8.4 (3306) | Esquema `agronomia` |

Django conserva su sitio nativo en `/admin/` con CSRF. Los backends comparten MySQL y la identidad de las cuentas. Spring escribe imágenes, fotos de progreso y PDFs pendientes en un directorio configurable (`UPLOAD_DIR` / `PLANT_UPLOAD_DIR`).

## Diagramas del proyecto

### Arquitectura

```mermaid
%%{init: {"theme":"base","themeVariables":{"background":"#ffffff","primaryColor":"#e8f1ff","primaryTextColor":"#111827","primaryBorderColor":"#1d4ed8","lineColor":"#334155","secondaryColor":"#ecfdf5","tertiaryColor":"#fff7ed","textColor":"#111827","mainBkg":"#e8f1ff","nodeBorder":"#1d4ed8","clusterBkg":"#f1f5f9","clusterBorder":"#64748b","edgeLabelBackground":"#ffffff"}}}%%
flowchart LR
  subgraph clientes [Clientes]
    Android["App Android"]
    WebUsuario["Web de usuario (React, 5174)"]
    WebAdmin["Panel de administración (React, 5173)"]
  end

  Spring["Spring Boot (API de usuario, 8081)"]
  Django["Django (API de administración, 8000)"]
  MySQL[("MySQL Server 8.4 - agronomia")]
  Uploads[("Archivos privados - UPLOAD_DIR")]
  PlantNet["Pl@ntNet"]
  Qwen["Qwen"]
  Gemini["Gemini AI Studio"]
  Proveedores["Proveedor IA configurado o del sistema"]

  Android -->|/agronomia-api/api/| Spring
  WebUsuario -->|/agronomia-api/api/| Spring
  WebAdmin -->|/api/admin/| Django
  Spring -->|datos de usuario| MySQL
  Django -->|datos de administración| MySQL
  Spring --> Uploads
  Spring -->|identificación| PlantNet
  Spring -->|X-Client: mobile| Qwen
  Qwen -->|respaldo| Gemini
  Spring -->|web| Proveedores

  classDef client fill:#f1f5f9,stroke:#475569,color:#111827
  classDef service fill:#dbeafe,stroke:#1d4ed8,color:#111827
  classDef storage fill:#dcfce7,stroke:#15803d,color:#111827
  classDef external fill:#ffedd5,stroke:#c2410c,color:#111827
  class Android,WebUsuario,WebAdmin client
  class Spring,Django service
  class MySQL,Uploads storage
  class PlantNet,Qwen,Gemini,Proveedores external
```

Spring atiende a la app móvil y a la web de usuario; Django atiende al panel de administración. Ambos consultan el mismo esquema e identidad. Para el cliente móvil, Spring prioriza Qwen y usa Gemini como respaldo; el flujo web usa el proveedor configurado para la cuenta o el del sistema.

### Modelo entidad-relación (MER)

El diagrama representa las relaciones de clave foránea del esquema compartido descritas por los modelos Django y las migraciones Flyway. `batch_id` y `session_id` son identificadores de agrupación, no claves foráneas.

```mermaid
%%{init: {"theme":"base","themeVariables":{"background":"#ffffff","primaryColor":"#e8f1ff","primaryTextColor":"#111827","primaryBorderColor":"#1d4ed8","lineColor":"#334155","textColor":"#111827","entityBkgColor":"#e8f1ff","entityBorderColor":"#1d4ed8","entityTextColor":"#111827","attributeBackgroundColor":"#ffffff","attributeTextColor":"#111827","relationshipLabelBackground":"#ffffff","relationshipLabelColor":"#111827"}}}%%
erDiagram
  AUTH_USER {
    int id PK
    string username
    string email
  }
  PERFILES_USUARIO {
    bigint id PK
    int user_id FK
    string role
  }
  IMAGENES_PLANTA {
    string id PK
    int user_id FK
    string batch_id
    string relative_path
  }
  PROCESOS_IDENTIFICACION {
    string id PK
    int user_id FK
    string batch_id
    string status
  }
  IDENTIFICACIONES_PLANTA {
    string id PK
    int user_id FK
    string batch_id
    string scientific_name
  }
  MENSAJES_CHAT {
    string id PK
    int user_id FK
    string session_id
    string role
  }
  IMAGENES_PROGRESO_CHAT {
    string id PK
    int user_id FK
    string plant_id FK
    string message_id FK
  }
  IMPORTACIONES_HORARIO_PENDIENTES {
    string id PK
    int user_id FK
    string source_pdf
  }
  HORARIOS_SEMANALES {
    int user_id PK
    json classes
  }
  TAREAS_CUIDADO {
    string id PK
    int user_id FK
    string plant_id FK
    string title
  }
  PROVEEDORES_IA {
    string id PK
    int usuario_id FK
    string nombre
    string estado
  }
  PREFERENCIAS_USUARIO {
    int usuario_id PK
    string proveedor_id FK
    json preferencias
  }
  USO_IA_DIARIO {
    int usuario_id PK
    date fecha PK
    int llamadas
  }

  AUTH_USER ||--o| PERFILES_USUARIO : tiene
  AUTH_USER o|--o{ IMAGENES_PLANTA : sube
  AUTH_USER o|--o{ PROCESOS_IDENTIFICACION : inicia
  AUTH_USER o|--o{ IDENTIFICACIONES_PLANTA : obtiene
  AUTH_USER o|--o{ MENSAJES_CHAT : escribe
  AUTH_USER ||--o{ IMAGENES_PROGRESO_CHAT : adjunta
  AUTH_USER ||--o{ IMPORTACIONES_HORARIO_PENDIENTES : importa
  AUTH_USER ||--o| HORARIOS_SEMANALES : configura
  AUTH_USER ||--o{ TAREAS_CUIDADO : planifica
  AUTH_USER ||--o{ PROVEEDORES_IA : configura
  AUTH_USER ||--o| PREFERENCIAS_USUARIO : define
  AUTH_USER ||--o{ USO_IA_DIARIO : consume
  IDENTIFICACIONES_PLANTA ||--o{ IMAGENES_PROGRESO_CHAT : documenta
  IDENTIFICACIONES_PLANTA ||--o{ TAREAS_CUIDADO : recibe
  MENSAJES_CHAT ||--o{ IMAGENES_PROGRESO_CHAT : adjunta
  PROVEEDORES_IA o|--o{ PREFERENCIAS_USUARIO : seleccionado
```

### Gantt de pendientes

Plan estimado para los pendientes anotados en [PROGRESO.md](backend-spring/PROGRESO.md). Las duraciones y el inicio del **7 de diciembre de 2026** son una referencia editable, no fechas comprometidas.

```mermaid
%%{init: {"theme":"base","themeVariables":{"background":"#ffffff","primaryColor":"#dbeafe","primaryTextColor":"#111827","primaryBorderColor":"#1d4ed8","lineColor":"#334155","textColor":"#111827","taskBkgColor":"#dbeafe","taskTextColor":"#111827","taskBorderColor":"#1d4ed8","activeTaskBkgColor":"#dcfce7","activeTaskBorderColor":"#15803d","sectionBkgColor":"#f1f5f9","altSectionBkgColor":"#e2e8f0","gridColor":"#cbd5e1"}}}%%
gantt
  title Plan estimado de pendientes
  dateFormat YYYY-MM-DD
  axisFormat %d %b
  section App e IA
    Prueba móvil con Gemini y backend : 2026-12-07, 3d
  section Calidad y experiencia
    Incorporar fuentes WOFF2 con licencia : 2026-12-07, 2d
    Configurar pruebas UI y auditoría WCAG : 2026-12-09, 5d
  section Mantenimiento
    Actualizar Django antes de exposición : 2026-12-09, 5d
    Validación de regresión previa a demo : 2026-12-16, 2d
```

## Inicio rápido (Windows, desarrollo)

Requisitos mínimos: MySQL Server 8.4 en `3306`, JDK 17, Python 3.12 (ver `backend-django/requirements.txt`), Node.js 18+ y npm.

1. Aprovisiona MySQL y crea usuarios/tablas según `docs/sql/agronomia.sql` (copia temporal con credenciales sustituidas).
2. Configura entornos:
   - `backend-django/.env` desde `backend-django/.env.example`
   - `backend-spring/.env` desde `backend-spring/application-example.env`
3. Dependencias:
   ```powershell
   py -3.12 -m venv backend-django\.venv
   & backend-django\.venv\Scripts\python.exe -m pip install -r backend-django\requirements.txt
   npm.cmd --prefix web-user ci
   npm.cmd --prefix web-admin ci
   ```
4. Demo automática (recomendada):
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\iniciar-demo.ps1
   powershell -ExecutionPolicy Bypass -File scripts\check-servicios.ps1
   ```
   También puedes usar `iniciar-Agronom-IA.bat` (eleva permisos e intenta levantar servicios). Los listeners por defecto usan `127.0.0.1`; usa `-ExponerRed` solo si lo necesitas y revisa firewall/CORS/hosts.
5. Datos demo: `py manage.py seed_demo` en `backend-django` (cuentas `admin` / `agricultor`, ver variables `DEMO_*` si las defines).

## Contratos y notas clave

- Usuario (Spring): API Bearer, carga hasta 5 JPEG/PNG. Rutas conservan compatibilidad como `images.php` donde aplica.
- Admin (Django): token Bearer firmado (vigencia 8 h), sitio `/admin/` con CSRF.
- Migraciones: Django maneja migraciones históricas del dominio compartido; Flyway aplica V2/V3 en Spring (proveedores IA, preferencias, cuota diaria). Ver `backend-spring/README.md`.
- Webs SPA: en producción debes servir `index.html` para rutas del cliente y mantener el proxy/reverse proxy a las APIs.

## Despliegue en un servidor (producción o pruebas)

Esta guía resume el despliegue real del repositorio. Ajusta rutas, usuario del sistema y dominio a tu infraestructura.

### Arquitectura

- **MySQL Server 8.4** (mismo esquema `agronomia` para Django y Spring). No usar MariaDB como sustituto si quieres el mismo comportamiento verificado.
- **Backend Django (admin)**: app WSGI `agronomia.wsgi` (ver `backend-django/agronomia/wsgi.py`). Exponer tras reverse proxy en `https://TU_HOST/api/admin/` y opcionalmente `https://TU_HOST/admin/`.
- **Backend Spring (usuario)**: JAR `agronomia-backend-0.1.0-SNAPSHOT.jar` (build con Maven). Expone `.../agronomia-api/api/` (puerto por defecto 8081).
- **Web usuario (`web-user`)** y **panel admin (`web-admin`)**: builds estáticos (`npm run build`) servidos por Nginx/Apache/Caddy. Deben hacer proxy a las APIs (mismas rutas que en desarrollo) y `web-user` debe tener fallback a `index.html` para rutas SPA.

### 1) Base de datos

1. Crear base `agronomia` y usuarios `agronomia_admin` (migraciones/DDL según tu proceso) y `agronomia_api` (solo DML necesario). Referencia: `docs/sql/agronomia.sql` y READMEs de backend.
2. Asegurar que las migraciones históricas de Django se aplican antes de que Spring use tablas nuevas (orden habitual: `migrar-db.ps1`/`manage.py migrate` con usuario de migración, luego arranque de Spring). En servidores Linux usa el mismo flujo equivalente (`scripts/migrar-db.ps1` llama a Django con variables cargadas desde `backend-django/.env`).

### 2) Backend Django (panel admin)

1. En el servidor, copiar el proyecto o el directorio `backend-django/` y crear venv (Python 3.12 recomendado para compatibilidad con `requirements.txt`):
   ```bash
   python3.12 -m venv .venv
   .venv/bin/pip install -r requirements.txt
   ```
2. Crear `backend-django/.env` (no commitear). Variables relevantes (ver `backend-django/.env.example`): `DJANGO_SECRET_KEY`, `DJANGO_DEBUG=False`, `ALLOWED_HOSTS`, `CORS_ALLOWED_ORIGINS` (si aplica), `DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASSWORD`, y opcionalmente `PLANT_UPLOAD_DIR` si el panel lee archivos del volumen de Spring.
3. Aplicar migraciones con cuenta de migración:
   ```bash
   # desde repo raíz en Linux, equivalente a migrar-db.ps1:
   cd backend-django
   export USE_SQLITE=0
   export DB_NAME=... DB_HOST=... DB_PORT=3306 DB_USER=agronomia_admin DB_PASSWORD=...
   .venv/bin/python manage.py migrate
   ```
   O ejecutar el script PowerShell solo si usas Windows Server; en Linux replica su lógica.
4. Ejecutar con un servidor WSGI (ejemplo Gunicorn):
   ```bash
   .venv/bin/gunicorn agronomia.wsgi:application --bind 127.0.0.1:8000 --workers 2
   ```
   `manage.py runserver` no es adecuado para producción.
5. Servir estáticos del admin si los usas: `collectstatic` y servir `STATIC_ROOT` desde el proxy (revisar `settings.py`/`STATIC_URL` actual del repo).
6. Nota: Django 4.2 en este stack es para desarrollo según README; antes de exposición pública amplia, planifica actualización de Django y dependencias.

### 3) Backend Spring (API usuario)

1. Build en máquina de CI o en servidor con JDK 17 y Maven:
   ```bash
   cd backend-spring
   ./mvnw -q -DskipTests package
   ```
   Resultado: `target/agronomia-backend-0.1.0-SNAPSHOT.jar`.
2. Crear `backend-spring/.env` desde `application-example.env` con valores de producción (secretos fuertes, `USER_TOKEN_SECRET` largo, claves API solo en servidor, `UPLOAD_DIR` en volumen persistente con permisos estrictos).
3. Ejecutar:
   ```bash
   java -jar target/agronomia-backend-0.1.0-SNAPSHOT.jar --server.address=127.0.0.1 --server.port=8081
   ```
   En producción usa un servicio systemd (o contenedor) y variables de entorno/archivo `.env` según tu arranque. Flyway se ejecuta al iniciar Spring.
4. Asegurar que `UPLOAD_DIR` existe, es escribible por el proceso y no es público por HTTP directo salvo que lo diseñes así (los archivos se sirven a través de la API autenticada según el código actual).

### 4) Webs (usuario y panel)

1. Configurar URLs/base paths si no usas el mismo host: en build de Vite puede requerir ajustes de `base`/proxy según despliegue. Revisa `web-user/vite.config.js` y `web-admin/vite.config.js`.
2. Construir:
   ```bash
   cd web-user && npm ci && npm run build
   cd ../web-admin && npm ci && npm run build
   ```
   Salida en `dist/` (cada app).
3. Servir con Nginx/Caddy:
   - Servir `web-user/dist` como sitio principal del usuario; para rutas SPA, `try_files $uri $uri/ /index.html;`.
   - Servir `web-admin/dist` en otro dominio/subruta; igual con fallback a `index.html`.
   - Proxy inverso:
     - `/agronomia-api/` → Spring (`http://127.0.0.1:8081`)
     - `/api/admin/` y `/admin/` (si usas admin Django) → Django (`http://127.0.0.1:8000`), conservando headers necesarios (Host, X-Forwarded-Proto) y CSRF según corresponda.

### 5) Checklist de seguridad y operación

- `DJANGO_DEBUG=False`, `DJANGO_SECRET_KEY` único y fuerte; secretos no en git.
- `USER_TOKEN_SECRET` y claves maestras (`AI_KEYS_MASTER_KEY`, etc.) solo en entorno seguro.
- HTTPS terminado en el reverse proxy; ajustar `ALLOWED_HOSTS`, CORS y cookies si aplica.
- Backups de MySQL y del directorio `UPLOAD_DIR`.
- Limitar acceso a puertos internos (solo proxy). Para varias instancias, considera límites/rate limiting compartidos (ver READMEs de backend).
- Verificación post-despliegue: `scripts/check-servicios.ps1` no aplica en Linux; usa `curl` a `/api/admin/health`, `/agronomia-api/api/health` y carga de webs.

### Referencias en el repo

- [Backend usuario Spring](backend-spring/README.md)
- [Panel Django](backend-django/README.md)
- [Web usuario](web-user/README.md)
- [Base de datos](docs/BASE-DATOS.md)
- [Configuración IA](docs/CONFIG-IA.md)
- Scripts locales: `scripts/iniciar-demo.ps1`, `scripts/migrar-db.ps1`, `scripts/check-servicios.ps1`

## Contratos y mantenimiento (resumen)

- La API de usuario acepta hasta cinco JPEG/PNG autenticados mediante `Authorization: Bearer`. Conserva rutas de compatibilidad indicadas en Spring.
- Panel usa token Bearer firmado por Django (8 h); usuario usa token firmado por Spring.
- Migraciones históricas Django + Flyway (Spring) para evolución del esquema compartido.
- [Progreso](backend-spring/PROGRESO.md)
