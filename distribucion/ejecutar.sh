#!/usr/bin/env bash
# Domina ERP · Café de Especialidad — arranque en Linux
# Requiere Java 21 o superior instalado.
DIR="$(cd "$(dirname "$0")" && pwd)"
JAR="$DIR/domina-erp-linux.jar"

if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA="$JAVA_HOME/bin/java"
elif command -v java >/dev/null 2>&1; then
    JAVA="java"
else
    echo "No se encontró Java. Se necesita Java 21 o superior."
    echo "Instálalo (por ejemplo: sudo apt install openjdk-21-jre  ó  sudo pacman -S jre21-openjdk)."
    exit 1
fi

VERSION_TEXTO=$("$JAVA" -version 2>&1 | head -n 1 | sed -E 's/.*version "([^"]+)".*/\1/')
MAYOR=$(echo "$VERSION_TEXTO" | cut -d. -f1)
if [ "$MAYOR" = "1" ]; then
    MAYOR=$(echo "$VERSION_TEXTO" | cut -d. -f2)
fi
MAYOR=$(echo "$MAYOR" | sed -E 's/[^0-9].*//')

if [ -z "$MAYOR" ] || [ "$MAYOR" -lt 21 ]; then
    echo "Se necesita Java 21 o superior. Versión encontrada: ${VERSION_TEXTO:-desconocida}."
    exit 1
fi

if [ ! -f "$JAR" ]; then
    echo "No se encontró $JAR"
    exit 1
fi

# Consulta RENIEC/SUNAT: la app lee el token de la variable de entorno FACTILIZA_TOKEN
# o de config/local.properties en esta carpeta (por eso se ejecuta desde aquí).
cd "$DIR" || exit 1

# Si la letra se ve pequeña en pantallas HiDPI, agregar: -Dglass.gtk.uiScale=1.5
exec "$JAVA" -jar "$JAR" "$@"
