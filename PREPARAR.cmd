@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>&1 || goto error
where npm.cmd >nul 2>&1 || goto error
cd frontend
call npm.cmd ci || goto error
call npm.cmd run build || goto error
cd ..
if exist backend\src\main\resources\static rmdir /s /q backend\src\main\resources\static
mkdir backend\src\main\resources\static
xcopy frontend\dist\* backend\src\main\resources\static\ /E /I /Y >nul || goto error
cd backend
call mvnw.cmd -DskipTests package || goto error
cd ..
if not exist entrega mkdir entrega
copy /Y backend\target\backend-0.0.1-SNAPSHOT.jar entrega\inventario.jar >nul || goto error
copy /Y ABRIR.cmd entrega\ABRIR.cmd >nul
copy /Y RESPALDAR.cmd entrega\RESPALDAR.cmd >nul
echo Compilado. Falta copiar Java 17 compatible con Windows 8.1 a entrega\java y probar.
pause
exit /b 0
:error
echo Error de preparacion. No instalar todavia.
pause
exit /b 1
