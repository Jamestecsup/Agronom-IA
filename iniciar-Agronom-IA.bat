<# : batch portion
@echo off
title Iniciar Agronom-IA
chcp 65001 >nul
cd /d "%~dp0"

net session >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo Solicitando permisos de administrador para iniciar el servicio MySQL Server...
    powershell.exe -NoProfile -ExecutionPolicy Bypass -Command "Start-Process cmd.exe -ArgumentList '/c \"\"%~f0\"\"' -Verb RunAs"
    exit /b
)

set "BAT_FILE=%~f0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -Command "iex ((Get-Content -LiteralPath '%~f0') -join [Environment]::NewLine)"
if %ERRORLEVEL% neq 0 (
    echo.
    echo [ERROR] No se pudo completar el inicio de Agronom-IA.
    pause
)
exit /b %ERRORLEVEL%
: end batch / begin powershell #>

$ErrorActionPreference = "Stop"

try {
    Add-Type @"
using System;
using System.Runtime.InteropServices;
public class ConsoleUtils {
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern IntPtr GetStdHandle(int nStdHandle);
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern bool GetConsoleMode(IntPtr hConsoleHandle, out uint lpMode);
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern bool SetConsoleMode(IntPtr hConsoleHandle, uint dwMode);
    public static void DisableQuickEdit() {
        IntPtr handle = GetStdHandle(-10);
        uint mode;
        if (GetConsoleMode(handle, out mode)) {
            mode &= ~0x0040u;
            mode |= 0x0080u;
            SetConsoleMode(handle, mode);
        }
    }
}
"@ -ErrorAction SilentlyContinue
    [ConsoleUtils]::DisableQuickEdit()

    $dirActual = if ($env:BAT_FILE) { Split-Path -Parent $env:BAT_FILE.Trim().Trim('"').Trim("'") } else { (Get-Location).Path }
    $raiz = if (Test-Path (Join-Path $dirActual "backend-django")) {
        $dirActual
    } elseif (Test-Path (Join-Path (Split-Path -Parent $dirActual) "backend-django")) {
        Split-Path -Parent $dirActual
    } else {
        (Get-Location).Path
    }

    $jarSpring = Join-Path $raiz "backend-spring\target\agronomia-backend-0.1.0-SNAPSHOT.jar"
    $pythonDjango = Join-Path $raiz "backend-django\.venv\Scripts\python.exe"

    function Puerto-Abierto {
        param([int]$Puerto, [string]$Equipo = "127.0.0.1")
        return [bool](Test-NetConnection -ComputerName $Equipo -Port $Puerto `
            -InformationLevel Quiet -WarningAction SilentlyContinue)
    }

    function Esperar-Puerto {
        param([int]$Puerto, [string]$Nombre, [int]$Segundos = 60, [string]$Equipo = "127.0.0.1")
        for ($i = 1; $i -le $Segundos; $i++) {
            if (Puerto-Abierto $Puerto $Equipo) { return }
            Start-Sleep -Seconds 1
        }
        throw "$Nombre no respondio en el puerto $Puerto tras $Segundos segundos."
    }

    function Detener-Puerto {
        param([int]$Puerto, [string]$Nombre)
        $conexiones = Get-NetTCPConnection -LocalPort $Puerto -ErrorAction SilentlyContinue
        if ($conexiones) {
            $pids = $conexiones | Select-Object -ExpandProperty OwningProcess -Unique
            foreach ($procId in $pids) {
                if ($procId -gt 0) {
                    Write-Host "      Cerrando proceso previo de $Nombre (PID: $procId)..." -ForegroundColor Yellow
                    Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue
                }
            }
            Start-Sleep -Milliseconds 600
        }
    }

    function Iniciar-Ventana {
        param([string]$Comando, [string]$Titulo)
        Start-Process -FilePath "powershell.exe" `
            -ArgumentList @("-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle = '$Titulo'; $Comando") `
            -WindowStyle Normal | Out-Null
    }

    function Spring-BootJar-Valido {
        param([string]$Ruta)
        if (-not (Test-Path $Ruta)) { return $false }
        Add-Type -AssemblyName System.IO.Compression.FileSystem -ErrorAction SilentlyContinue
        try {
            $archivoZip = [System.IO.Compression.ZipFile]::OpenRead($Ruta)
            try {
                $tieneClases = $archivoZip.Entries | Where-Object { $_.FullName -like "BOOT-INF/classes/*" } | Select-Object -First 1
                $tieneDependencias = $archivoZip.Entries | Where-Object { $_.FullName -like "BOOT-INF/lib/*" } | Select-Object -First 1
                return [bool]($tieneClases -and $tieneDependencias)
            } finally {
                $archivoZip.Dispose()
            }
        } catch {
            return $false
        }
    }

    function Spring-Requiere-Compilar {
        param([string]$RutaJar, [string]$RutaSrc)
        if (-not (Spring-BootJar-Valido $RutaJar)) { return $true }
        $fechaJar = (Get-Item $RutaJar).LastWriteTime
        $archivoMasReciente = Get-ChildItem -Path $RutaSrc -Recurse -File -ErrorAction SilentlyContinue |
            Sort-Object LastWriteTime -Descending | Select-Object -First 1
        if ($archivoMasReciente -and $archivoMasReciente.LastWriteTime -gt $fechaJar) {
            return $true
        }
        return $false
    }

    Write-Host ""
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host "       Agronom-IA | Inicializador de Backends             " -ForegroundColor Green
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host ""

    # 1. Limpieza de procesos residuales -----------------------------------
    Write-Host "[1/5] Comprobando procesos previos..." -ForegroundColor Cyan
    Detener-Puerto 8000 "Django"
    Detener-Puerto 8081 "Spring Boot"
    Detener-Puerto 5174 "Web de Usuario"
    Detener-Puerto 5173 "Panel Admin Web"
    Write-Host "      Puertos liberados." -ForegroundColor Green

    # 2. Base de datos MySQL Server ----------------------------------------
    Write-Host "[2/5] Verificando servicio de base de datos MySQL Server..." -ForegroundColor Cyan
    $servicioMySQL = Get-Service -Name "MySQL80" -ErrorAction SilentlyContinue
    if ($servicioMySQL -and $servicioMySQL.Status -ne "Running") {
        # Si otro proceso ocupa 3306 (por ejemplo XAMPP MariaDB), detenerlo para usar MySQL Server 8
        $conexiones3306 = Get-NetTCPConnection -LocalPort 3306 -ErrorAction SilentlyContinue
        if ($conexiones3306) {
            $pids3306 = $conexiones3306 | Select-Object -ExpandProperty OwningProcess -Unique
            foreach ($p in $pids3306) {
                if ($p -gt 0) {
                    Write-Host "      Liberando puerto 3306 (cerrando proceso previo PID $p)..." -ForegroundColor Yellow
                    Stop-Process -Id $p -Force -ErrorAction SilentlyContinue
                }
            }
            Start-Sleep -Seconds 1
        }
        $svcCim = Get-CimInstance Win32_Service -Filter "Name='MySQL80'" -ErrorAction SilentlyContinue
        if ($svcCim -and $svcCim.PathName -match '^"([^"]+)"') {
            $exeActual = $Matches[1]
            $exe84 = "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqld.exe"
            if (-not (Test-Path $exeActual) -and (Test-Path $exe84)) {
                Write-Host "      Actualizando ruta del servicio MySQL80 a MySQL Server 8.4..." -ForegroundColor Yellow
                $nuevaRuta = $svcCim.PathName.Replace($exeActual, $exe84)
                $argSc = 'config MySQL80 binPath= "' + $nuevaRuta.Replace('"', '\"') + '"'
                Start-Process -FilePath "sc.exe" -ArgumentList $argSc -Wait -NoNewWindow
            }
        }
        Write-Host "      Iniciando servicio Windows MySQL80 (MySQL Server)..." -ForegroundColor Yellow
        try {
            Start-Service -Name "MySQL80" -ErrorAction Stop
            Write-Host "      Servicio Windows MySQL80 iniciado." -ForegroundColor Green
        } catch {
            Write-Host "      Aviso: $($_.Exception.Message)" -ForegroundColor Yellow
        }
    }

    # Esperar a que responda en el puerto 3306
    for ($i = 0; $i -lt 30; $i++) {
        if (Puerto-Abierto 3306) { break }
        Start-Sleep -Seconds 1
    }

    if (-not (Puerto-Abierto 3306)) {
        throw "No se pudo levantar MySQL Server en el puerto 3306. Inicia el servicio MySQL80 manualmente."
    }
    Write-Host "      MySQL Server activo en puerto 3306." -ForegroundColor Green

    # 2.1 Verificar si la base de datos existe; si no, crearla y migrar -----
    Write-Host "      Comprobando base de datos 'agronomia'..." -ForegroundColor Gray
    if (-not (Test-Path $pythonDjango)) {
        throw "Falta el entorno virtual de Django en backend-django/.venv."
    }

    $dbInitScript = @'
from dotenv import dotenv_values
import pymysql
import sys

config = dotenv_values(".env")
host = config.get("DB_HOST", "127.0.0.1")
port = int(config.get("DB_PORT", 3306))
admin_user = config.get("DB_MIGRATE_USER", "agronomia_admin")
admin_pwd = config.get("DB_MIGRATE_PASSWORD", "")
api_user = config.get("DB_USER", "agronomia_api")
api_pwd = config.get("DB_PASSWORD", "")
db_name = config.get("DB_NAME", "agronomia")

can_connect = False
try:
    c = pymysql.connect(host=host, port=port, user=admin_user, password=admin_pwd)
    can_connect = True
    c.close()
except Exception:
    pass

if not can_connect:
    root_conn = None
    for r_pwd in (config.get("DB_ROOT_PASSWORD", ""), "", admin_pwd):
        try:
            root_conn = pymysql.connect(host=host, port=port, user="root", password=r_pwd)
            break
        except Exception:
            continue
    if root_conn:
        with root_conn.cursor() as cur:
            cur.execute(f"CREATE DATABASE IF NOT EXISTS `{db_name}` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
            for h in ("127.0.0.1", "localhost", "%"):
                cur.execute(f"CREATE USER IF NOT EXISTS '{admin_user}'@'{h}' IDENTIFIED BY %s", (admin_pwd,))
                cur.execute(f"ALTER USER '{admin_user}'@'{h}' IDENTIFIED BY %s", (admin_pwd,))
                cur.execute(f"GRANT ALL PRIVILEGES ON `{db_name}`.* TO '{admin_user}'@'{h}'")
                cur.execute(f"CREATE USER IF NOT EXISTS '{api_user}'@'{h}' IDENTIFIED BY %s", (api_pwd,))
                cur.execute(f"ALTER USER '{api_user}'@'{h}' IDENTIFIED BY %s", (api_pwd,))
                cur.execute(f"GRANT SELECT, INSERT, UPDATE, DELETE ON `{db_name}`.* TO '{api_user}'@'{h}'")
            cur.execute("FLUSH PRIVILEGES")
        root_conn.commit()
        root_conn.close()
    else:
        print("NEED_ROOT_RESET")
        sys.exit(0)

try:
    conn = pymysql.connect(host=host, port=port, user=admin_user, password=admin_pwd, database=db_name)
    with conn.cursor() as cur:
        cur.execute("SHOW TABLES LIKE 'imagenes_planta'")
        has_new = cur.fetchone()
        cur.execute("SHOW TABLES LIKE 'plant_images'")
        has_old = cur.fetchone()
        if not has_new and not has_old:
            cur.execute("""
            CREATE TABLE IF NOT EXISTS plant_images (
              id CHAR(36) NOT NULL PRIMARY KEY,
              batch_id CHAR(36) NOT NULL,
              relative_path VARCHAR(255) NOT NULL UNIQUE,
              mime_type VARCHAR(32) NOT NULL,
              file_size BIGINT UNSIGNED NOT NULL,
              width INT UNSIGNED NOT NULL,
              height INT UNSIGNED NOT NULL,
              processing_status ENUM('pending', 'processed', 'failed') NOT NULL DEFAULT 'pending',
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              INDEX idx_plant_images_batch (batch_id),
              INDEX idx_plant_images_created (created_at)
            ) ENGINE=InnoDB
            """)
    conn.commit()
    conn.close()
    print("DB_READY")
except Exception as e:
    sys.exit(f"Error MySQL: {e}")
'@

    Push-Location (Join-Path $raiz "backend-django")
    try {
        $resultado = $dbInitScript | & $pythonDjango -
        if ($resultado -match "NEED_ROOT_RESET") {
            Write-Host "      Restableciendo clave root y usuarios en MySQL Server..." -ForegroundColor Yellow
            Stop-Service -Name "MySQL80" -Force -ErrorAction SilentlyContinue
            for ($w = 0; $w -lt 20; $w++) {
                if (-not (Puerto-Abierto 3306)) { break }
                Start-Sleep -Seconds 1
            }

            $mysqldExe = if (Test-Path "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqld.exe") {
                "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqld.exe"
            } else {
                "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe"
            }
            $myIni = "C:\ProgramData\MySQL\MySQL Server 8.0\my.ini"
            $tempSql = Join-Path $env:TEMP "agronomia_init.sql"

            $sqlGenScript = @'
import sys
from dotenv import dotenv_values
c = dotenv_values(".env")
admin_pwd = c.get("DB_MIGRATE_PASSWORD", "")
api_pwd = c.get("DB_PASSWORD", "")
root_pwd = c.get("DB_ROOT_PASSWORD", "Admin12345")
sql = f"""
ALTER USER 'root'@'localhost' IDENTIFIED BY '{root_pwd}';
CREATE DATABASE IF NOT EXISTS agronomia CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'agronomia_admin'@'localhost' IDENTIFIED BY '{admin_pwd}';
ALTER USER 'agronomia_admin'@'localhost' IDENTIFIED BY '{admin_pwd}';
GRANT ALL PRIVILEGES ON agronomia.* TO 'agronomia_admin'@'localhost';

CREATE USER IF NOT EXISTS 'agronomia_admin'@'127.0.0.1' IDENTIFIED BY '{admin_pwd}';
ALTER USER 'agronomia_admin'@'127.0.0.1' IDENTIFIED BY '{admin_pwd}';
GRANT ALL PRIVILEGES ON agronomia.* TO 'agronomia_admin'@'127.0.0.1';

CREATE USER IF NOT EXISTS 'agronomia_admin'@'%' IDENTIFIED BY '{admin_pwd}';
ALTER USER 'agronomia_admin'@'%' IDENTIFIED BY '{admin_pwd}';
GRANT ALL PRIVILEGES ON agronomia.* TO 'agronomia_admin'@'%';

CREATE USER IF NOT EXISTS 'agronomia_api'@'localhost' IDENTIFIED BY '{api_pwd}';
ALTER USER 'agronomia_api'@'localhost' IDENTIFIED BY '{api_pwd}';
GRANT SELECT, INSERT, UPDATE, DELETE ON agronomia.* TO 'agronomia_api'@'localhost';

CREATE USER IF NOT EXISTS 'agronomia_api'@'127.0.0.1' IDENTIFIED BY '{api_pwd}';
ALTER USER 'agronomia_api'@'127.0.0.1' IDENTIFIED BY '{api_pwd}';
GRANT SELECT, INSERT, UPDATE, DELETE ON agronomia.* TO 'agronomia_api'@'127.0.0.1';

CREATE USER IF NOT EXISTS 'agronomia_api'@'%' IDENTIFIED BY '{api_pwd}';
ALTER USER 'agronomia_api'@'%' IDENTIFIED BY '{api_pwd}';
GRANT SELECT, INSERT, UPDATE, DELETE ON agronomia.* TO 'agronomia_api'@'%';

FLUSH PRIVILEGES;
"""
with open(sys.argv[1], "w", encoding="utf-8") as f:
    f.write(sql)
'@
            $sqlGenScript | & $pythonDjango - $tempSql

            if (Test-Path $mysqldExe) {
                $argIni = if (Test-Path $myIni) { "--defaults-file=`"$myIni`"" } else { "" }
                $proc = Start-Process -FilePath $mysqldExe -ArgumentList "$argIni", "--init-file=`"$tempSql`"", "--console" -PassThru -WindowStyle Hidden
                for ($w = 0; $w -lt 25; $w++) {
                    if ($proc.HasExited -or (Puerto-Abierto 3306)) { break }
                    Start-Sleep -Seconds 1
                }
                Start-Sleep -Seconds 2
                if (-not $proc.HasExited) {
                    Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue
                }
                for ($w = 0; $w -lt 15; $w++) {
                    if (-not (Puerto-Abierto 3306)) { break }
                    Start-Sleep -Seconds 1
                }
            }
            Remove-Item -Path $tempSql -Force -ErrorAction SilentlyContinue
            Start-Service -Name "MySQL80" -ErrorAction SilentlyContinue
            for ($k = 0; $k -lt 25; $k++) {
                if (Puerto-Abierto 3306) { break }
                Start-Sleep -Seconds 1
            }
            $resultado = $dbInitScript | & $pythonDjango -
            if ($resultado -match "NEED_ROOT_RESET") {
                throw "No se pudieron restablecer las credenciales de MySQL (requiere ejecutar como administrador)."
            }
        }

        if ($LASTEXITCODE -ne 0) {
            throw "Fallo al comprobar o crear la base de datos: $resultado"
        }
    } finally {
        Pop-Location
    }

    # Aplicar migraciones para crear tablas base
    Push-Location $raiz
    try {
        & (Join-Path $raiz "scripts\migrar-db.ps1")
        if ($LASTEXITCODE -ne 0) {
            throw "Fallaron las migraciones en scripts/migrar-db.ps1."
        }
    } finally {
        Pop-Location
    }

    # Asegurar usuarios demo por defecto (admin y agricultor)
    Push-Location (Join-Path $raiz "backend-django")
    try {
        & ".\.venv\Scripts\python.exe" manage.py seed_demo
    } finally {
        Pop-Location
    }
    Write-Host "      Base de datos 'agronomia', tablas y usuarios demo verificados." -ForegroundColor Green

    # 3. Iniciar Django (Administracion, puerto 8000) -----------------------
    Write-Host "[3/5] Iniciando Django (administracion, puerto 8000)..." -ForegroundColor Cyan
    $cmdDjango = "Set-Location '$raiz\backend-django'; " +
                 "Write-Host '=========================================' -ForegroundColor Cyan; " +
                 "Write-Host ' Django | Backend de Administracion     ' -ForegroundColor Cyan; " +
                 "Write-Host ' Escuchando en http://127.0.0.1:8000    ' -ForegroundColor Cyan; " +
                 "Write-Host '=========================================' -ForegroundColor Cyan; " +
                 "& '.\.venv\Scripts\python.exe' manage.py runserver 127.0.0.1:8000 --noreload"
    Iniciar-Ventana $cmdDjango "Django (8000)"
    Esperar-Puerto 8000 "Django" 45
    Write-Host "      Django listo en http://127.0.0.1:8000" -ForegroundColor Green

    # 4. Iniciar Spring Boot (Usuario, puerto 8081) -------------------------
    Write-Host "[4/5] Iniciando Spring Boot (usuario, puerto 8081)..." -ForegroundColor Cyan
    $srcSpring = Join-Path $raiz "backend-spring\src"
    if (Spring-Requiere-Compilar $jarSpring $srcSpring) {
        Write-Host "      Compilando jar de Spring Boot con los ultimos cambios..." -ForegroundColor Yellow
        Push-Location (Join-Path $raiz "backend-spring")
        try {
            .\mvnw.cmd -q -DskipTests package
            if ($LASTEXITCODE -ne 0 -or -not (Spring-BootJar-Valido $jarSpring)) {
                throw "No se pudo generar el jar de Spring Boot."
            }
        } finally {
            Pop-Location
        }
        Write-Host "      Compilacion de Spring Boot finalizada." -ForegroundColor Green
    }

    $javaExe = if (Test-Path "C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\java.exe") {
        "C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\java.exe"
    } elseif ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
        "$env:JAVA_HOME\bin\java.exe"
    } else {
        "java"
    }

    $cmdSpring = "Set-Location '$raiz\backend-spring'; " +
                 "Write-Host '=========================================' -ForegroundColor Green; " +
                 "Write-Host ' Spring Boot | Backend de Usuario       ' -ForegroundColor Green; " +
                 "Write-Host ' Escuchando en http://127.0.0.1:8081    ' -ForegroundColor Green; " +
                 "Write-Host '=========================================' -ForegroundColor Green; " +
                 "& '$javaExe' -jar 'target\agronomia-backend-0.1.0-SNAPSHOT.jar' '--server.address=127.0.0.1'"
    Iniciar-Ventana $cmdSpring "Spring Boot (8081)"
    Esperar-Puerto 8081 "Spring Boot" 60
    Write-Host "      Spring Boot listo en http://127.0.0.1:8081" -ForegroundColor Green

    # 5. Iniciar Webs ------------------------------------------------------
    Write-Host "[5/5] Iniciando webs de Agronom-IA..." -ForegroundColor Cyan
    $webs = @(
        @{ Puerto = 5174; Carpeta = "web-user"; Nombre = "Web de Usuario" },
        @{ Puerto = 5173; Carpeta = "web-admin"; Nombre = "Panel Admin Web" }
    )
    foreach ($w in $webs) {
        $rutaWeb = Join-Path $raiz $w.Carpeta
        if (-not (Test-Path (Join-Path $rutaWeb "node_modules"))) {
            Write-Host "      Falta $($w.Carpeta)\node_modules. Omitiendo..." -ForegroundColor Yellow
            continue
        }
        $cmdWeb = "Set-Location '$rutaWeb'; " +
                  "Write-Host '=========================================' -ForegroundColor Cyan; " +
                  "Write-Host ' $($w.Nombre) (http://localhost:$($w.Puerto)) ' -ForegroundColor Cyan; " +
                  "Write-Host '=========================================' -ForegroundColor Cyan; " +
                  "npm.cmd run dev"
        Iniciar-Ventana $cmdWeb "$($w.Nombre) ($($w.Puerto))"
        Esperar-Puerto $w.Puerto $w.Nombre 45
        Write-Host "      $($w.Nombre) lista en http://localhost:$($w.Puerto)" -ForegroundColor Green
    }

    # Resumen final --------------------------------------------------------
    Write-Host ""
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host "  Servicios y Webs de Agronom-IA encendidos con exito!    " -ForegroundColor Green
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host "  * MySQL Database : 127.0.0.1:3306 (agronomia)" -ForegroundColor White
    Write-Host "  * Django Admin   : http://127.0.0.1:8000/api/admin/health" -ForegroundColor White
    Write-Host "  * Spring Usuario : http://127.0.0.1:8081/agronomia-api/api/health" -ForegroundColor White
    Write-Host "  * Web de Usuario : http://localhost:5174" -ForegroundColor White
    Write-Host "  * Panel Admin Web: http://localhost:5173" -ForegroundColor White
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host ""
    Write-Host "Puedes cerrar esta ventana cuando desees. Los backends continuaran" -ForegroundColor Gray
    Write-Host "ejecutandose en sus ventanas dedicadas." -ForegroundColor Gray
    Write-Host ""
    Write-Host "Presiona cualquier tecla para finalizar este lanzador..." -ForegroundColor DarkGray
    $null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")
} catch {
    Write-Host ""
    Write-Host "==========================================================" -ForegroundColor Red
    Write-Host "  ERROR DURANTE EL INICIO DE AGRONOM-IA                   " -ForegroundColor Red
    Write-Host "==========================================================" -ForegroundColor Red
    Write-Host "Detalle: $($_.Exception.Message)" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "Presiona cualquier tecla para salir..." -ForegroundColor DarkGray
    $null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")
    exit 1
}
