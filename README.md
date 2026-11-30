# Agronom-IA

Agronom-IA identifica plantas con Pl@ntNet y genera fichas orientativas de cuidado con IA. El usuario puede guardar identificaciones, chatear sobre una planta y planificar cuidados alrededor de su horario.

| Cliente | Backend local | API |
|---|---|---|
| Android y React de usuario (5174) | Spring Boot (8081) | `/agronomia-api/api/` |
| React de administración (5173) | Django (8000) | `/api/admin/` |
| Ambos backends | MySQL Server 8.4 (3306) | Esquema `agronomia` |

Django conserva su sitio nativo en `/admin/` con CSRF. Los backends comparten MySQL y la identidad de las cuentas. Spring escribe las imágenes en un directorio configurable. Si el panel necesita leer sus archivos, en un despliegue separado se monta ese directorio como solo lectura para Django.

## Instalación local en Windows

### Requisitos

- MySQL Server 8.4 en el puerto 3306, Java/JDK 17, Python 3.12.10 y Node.js 18 o posterior con npm. En Windows, Python 3.12.10 es el último instalador binario oficial de esa serie; los parches 3.12 posteriores se publican como código fuente. Descárgalo desde [Python.org](https://www.python.org/downloads/release/python-31210/).
- El módulo «MySQL» de XAMPP usa MariaDB; no es el MySQL Server 8.4 con el que se verificó este proyecto. Apache de XAMPP tampoco se usa en esta demo local. No ejecutes MariaDB y MySQL a la vez en el puerto 3306.
- `backend-django/requirements.txt` limita Django a 4.2, compatible hasta Python 3.12. Django 4.2 terminó su soporte de seguridad en abril de 2026; usa esta versión solo para desarrollo local y actualiza Django antes de exponer el panel. Consulta las [versiones y compatibilidad de Django](https://docs.djangoproject.com/en/6.0/faq/install/).

1. Inicia MySQL Server 8.4 y aprovisiona la base con una copia temporal privada de `docs/sql/agronomia.sql`. Sustituye sus dos marcadores por contraseñas distintas, ejecuta la copia desde `mysql -u root -p` con `SOURCE` y elimina la copia.
2. Copia `backend-django/.env.example` a `backend-django/.env` y `backend-spring/application-example.env` a `backend-spring/.env`. Usa `agronomia_api` para ejecutar y `agronomia_admin` para migrar. Configura valores independientes para `DJANGO_SECRET_KEY` y `USER_TOKEN_SECRET`. Pon `AI_API_KEY` y `PLANTNET_API_KEY` solo en el entorno de Spring.
3. Prepara las dependencias:

```powershell
py -3.12 -m venv backend-django\.venv
& backend-django\.venv\Scripts\python.exe -m pip install -r backend-django\requirements.txt
npm.cmd --prefix web-user ci
npm.cmd --prefix web-admin ci
```

4. Ejecuta la demo:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\iniciar-demo.ps1
powershell -ExecutionPolicy Bypass -File scripts\check-servicios.ps1
```

El script comprueba MySQL, aplica las migraciones de Django y arranca los cuatro servicios web. Spring registra la línea base Flyway 1 y valida el esquema. Los listeners usan `127.0.0.1` por defecto. Usa `-ExponerRed` solo si necesitas acceso desde la red y configura los hosts permitidos de Django y el firewall. `-ConEmulador` es independiente. Un servicio que ya escucha en su puerto se reutiliza. Para detener la demo cierra las ventanas de los procesos que abriste.

Para crear cuentas de demostración en desarrollo, ejecuta `manage.py seed_demo` desde Django después de migrar. Las cuentas son `admin` y `agricultor`. Consulta `DEMO_ADMIN_PASSWORD` y `DEMO_USER_PASSWORD` en el comando de alta si necesitas fijar valores propios.

## Contratos y mantenimiento

- La API de usuario acepta hasta cinco JPEG/PNG autenticados mediante `Authorization: Bearer`. Conserva la ruta `images.php` por compatibilidad con Android y web.
- El panel usa un token Bearer firmado por Django con vigencia de ocho horas. El usuario usa un token firmado por Spring. Las sesiones previas al cambio requieren iniciar sesión nuevamente.
- Las migraciones históricas de Django crean el esquema inicial. Flyway V2 y V3 añaden los proveedores, preferencias y uso diario de IA en Spring. Consulta el contrato de usuario y la configuración en el README de Spring.
- La web de usuario tiene rutas directas, jardín sincronizado y ajustes de apariencia, proveedor y privacidad. Configura el fallback de tu servidor web para servir `index.html` en las rutas de React y conserva el proxy de la API.
- [Backend de usuario Spring](backend-spring/README.md) · [Panel Django](backend-django/README.md) · [Web de usuario y pruebas](web-user/README.md) · [IA](docs/CONFIG-IA.md) · [Base de datos](docs/BASE-DATOS.md) · [Progreso](backend-spring/PROGRESO.md)
