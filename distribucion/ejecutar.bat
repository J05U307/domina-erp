@echo off
rem Domina ERP - Cafe de Especialidad - arranque en Windows
rem Requiere Java 21 o superior instalado.
setlocal EnableDelayedExpansion
set "JAR=%~dp0domina-erp-windows.jar"
set "JAVA=java"
set "JAVAW=javaw"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
    set "JAVA=%JAVA_HOME%\bin\java.exe"
    set "JAVAW=%JAVA_HOME%\bin\javaw.exe"
)
"%JAVA%" -version >nul 2>&1
if errorlevel 1 (
    echo No se encontro Java. Se necesita Java 21 o superior.
    echo Instalalo con: winget install EclipseAdoptium.Temurin.21.JRE
    pause
    exit /b 1
)
set "VERSION="
for /f "tokens=3" %%v in ('call "%JAVA%" -version 2^>^&1 ^| findstr /i "version"') do set "VERSION=%%~v"
for /f "tokens=1,2 delims=." %%a in ("!VERSION!") do (
    set "MAYOR=%%a"
    if "%%a"=="1" set "MAYOR=%%b"
)
for /f "delims=-+" %%m in ("!MAYOR!") do set "MAYOR=%%m"
if not defined MAYOR set "MAYOR=0"
if !MAYOR! LSS 21 (
    echo Se necesita Java 21 o superior. Version encontrada: !VERSION!.
    pause
    exit /b 1
)
if not exist "%JAR%" (
    echo No se encontro "%JAR%"
    pause
    exit /b 1
)
rem Consulta RENIEC/SUNAT: token en la variable de entorno FACTILIZA_TOKEN
rem o en config\local.properties dentro de esta carpeta.
cd /d "%~dp0"
rem Con --datos-demo se usa java (con consola) para ver el resumen y el codigo de salida.
echo %* | findstr /i /c:"--datos-demo" >nul
if not errorlevel 1 (
    "%JAVA%" -jar "%JAR%" %*
    set "CODIGO=!errorlevel!"
    pause
    exit /b !CODIGO!
)
start "" "%JAVAW%" -jar "%JAR%" %*
endlocal
