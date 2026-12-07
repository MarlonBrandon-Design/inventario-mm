@echo off
REM Copia de seguridad diaria de la base de datos (AS-04) para Windows.
REM Programela en el Programador de tareas de Windows para que corra cada noche.
set DESTINO=%USERPROFILE%\respaldos-inventario-mm
if not exist "%DESTINO%" mkdir "%DESTINO%"
for /f "tokens=1-3 delims=/- " %%a in ("%date%") do set HOY=%%c%%b%%a
if "%MM_DB_USUARIO%"=="" set MM_DB_USUARIO=mm_app
if "%MM_DB_CLAVE%"=="" set MM_DB_CLAVE=mm_clave_2026
set MYSQL_PWD=%MM_DB_CLAVE%
mysqldump -u %MM_DB_USUARIO% --single-transaction --routines --triggers inventario_mm > "%DESTINO%\inventario_mm_%HOY%.sql"
echo Respaldo creado en %DESTINO%
