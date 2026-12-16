@echo off
setlocal
cd /d "%~dp0" || exit /b 1
call codex.cmd --no-daemon %*
if errorlevel 1 (
    echo No se pudo iniciar Codex o la sesion termino con un error.
    pause
    exit /b 1
)
