@echo off
cd /d "%~dp0"
echo Cierra el servidor de inventario antes de continuar. Copia el respaldo tambien a una USB.
pause
powershell -NoProfile -Command "$ErrorActionPreference='Stop'; $src='datos\inventario.mv.db'; if(!(Test-Path $src)){throw 'No existe la base'}; $f=[IO.File]::Open((Resolve-Path $src).Path,'Open','Read','None'); try { $dir='respaldos'; New-Item -ItemType Directory -Force $dir | Out-Null; $dst=Join-Path $dir ('inventario-'+(Get-Date -Format yyyyMMdd-HHmmss)+'.mv.db'); $out=[IO.File]::Create($dst); try {$f.CopyTo($out)} finally {$out.Dispose()}; Write-Host $dst } finally {$f.Dispose()}"
if errorlevel 1 echo No se pudo respaldar. Cierra la aplicacion y reintenta.
pause
