@echo off
rem KORVIL - lancador do computador (Windows)
rem Baixe so este arquivo e de dois cliques: ele baixa o programa
rem nativo ao lado dele (se ainda nao tiver) e abre. Depois disso o
rem proprio programa se atualiza sozinho do repositorio ao abrir,
rem sem precisar baixar de novo. Bordas azul neon na tela nativa,
rem widget FLUXO no direito superior e Kai em segundo plano.
chcp 65001 >nul
cd /d "%~dp0"
title KORVIL
if not exist "korvil-kai-pc.pyw" (
  echo Baixando o KORVIL pela primeira vez...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -UseBasicParsing 'https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/computador/korvil-kai-pc.pyw' -OutFile 'korvil-kai-pc.pyw'"
)
if not exist "korvil-kai-pc.pyw" (
  echo Nao consegui baixar. Confira a internet e tente de novo.
  pause
  exit /b 1
)
where pythonw >nul 2>nul
if %errorlevel%==0 (
  start "" pythonw "%~dp0korvil-kai-pc.pyw" %*
  exit /b 0
)
where pyw >nul 2>nul
if %errorlevel%==0 (
  start "" pyw "%~dp0korvil-kai-pc.pyw" %*
  exit /b 0
)
where python >nul 2>nul
if %errorlevel%==0 (
  start "" python "%~dp0korvil-kai-pc.pyw" %*
  exit /b 0
)
echo Python nao encontrado neste computador.
echo Instale o Python 3 marcando "Add python.exe to PATH" e abra o KORVIL de novo:
start "" "https://www.python.org/downloads/windows/"
pause
