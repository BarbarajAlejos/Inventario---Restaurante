@echo off
cd /d "%~dp0"
if not exist java\bin\java.exe (echo Falta Java compatible en la carpeta java. & pause & exit /b 1)
if not exist inventario.jar (echo Falta inventario.jar. & pause & exit /b 1)
start "Inventario - navegador" /min powershell -NoProfile -Command "for($i=0;$i -lt 90;$i++){try{$r=Invoke-WebRequest -UseBasicParsing http://127.0.0.1:8080/ -TimeoutSec 2;if($r.StatusCode -eq 200){Start-Process 'http://127.0.0.1:8080/';break}}catch{};Start-Sleep -Seconds 2}"
java\bin\java.exe -jar inventario.jar --spring.profiles.active=local
pause
