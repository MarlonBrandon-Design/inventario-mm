#!/usr/bin/env bash
# Copia de seguridad diaria de la base de datos (AS-04).
# Programela con cron (Linux):   0 23 * * * /ruta/inventario-mm/scripts/respaldo.sh
# En Windows use scripts\respaldo.bat con el Programador de tareas.
set -euo pipefail
DESTINO="${MM_RESPALDOS:-$HOME/respaldos-inventario-mm}"
USUARIO="${MM_DB_USUARIO:-mm_app}"
mkdir -p "$DESTINO"
ARCHIVO="$DESTINO/inventario_mm_$(date +%Y%m%d_%H%M).sql.gz"
# La clave se toma de MYSQL_PWD para no dejarla en la linea de comandos
MYSQL_PWD="${MM_DB_CLAVE:-mm_clave_2026}" mysqldump -u "$USUARIO" --single-transaction --routines --triggers inventario_mm | gzip > "$ARCHIVO"
# Conserva los ultimos 30 respaldos
ls -1t "$DESTINO"/inventario_mm_*.sql.gz | tail -n +31 | xargs -r rm --
echo "Respaldo creado: $ARCHIVO"
