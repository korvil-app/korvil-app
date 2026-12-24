@echo off
chcp 65001 >nul
title KORVIL - Kai (computador) v18
cd /d "%~dp0"

rem Procura o Python ja instalado (py, pythonw ou python)
where py >nul 2>nul
if %errorlevel%==0 (
  start "" pyw -3 "%~dp0korvil-kai-pc.pyw" 2>nul || start "" py -3 "%~dp0korvil-kai-pc.pyw"
  exit /b 0
)
where pythonw >nul 2>nul
if %errorlevel%==0 (
  start "" pythonw "%~dp0korvil-kai-pc.pyw"
  exit /b 0
)
where python >nul 2>nul
if %errorlevel%==0 (
  start "" python "%~dp0korvil-kai-pc.pyw"
  exit /b 0
)

echo.
echo  KORVIL / Kai - computador
echo  -------------------------
echo  O Python ainda nao esta instalado neste PC.
echo  Vou abrir a pagina oficial do Python para voce instalar uma unica vez.
echo  Na instalacao, marque a opcao "Add python.exe to PATH".
echo  Depois de instalar, clique de novo neste arquivo: iniciar-korvil-kai.bat
echo  (Isso e so na primeira vez; as atualizacoes do Kai vem por dentro do
echo   proprio programa, por cima, sem instalar tudo de novo.)
echo.
start "" https://www.python.org/downloads/windows/
pause
