@echo off
rem KORVIL - lancador do computador (Windows)
rem Baixe so este arquivo e de dois cliques. Esta janela fica ABERTA
rem mostrando o que esta fazendo e qualquer erro - nada fecha calado.
rem Ele baixa o programa nativo ao lado dele (se ainda nao tiver),
rem tenta py, python e pythonw nesta ordem, e abre o KORVIL visivel
rem nesta janela. Depois disso o proprio programa se atualiza sozinho
rem do repositorio ao abrir, sem precisar baixar de novo.
rem Bordas azul neon na tela nativa, widget FLUXO no direito superior
rem e Kai em segundo plano.
setlocal EnableDelayedExpansion
set "KORVIL_ARGS=%*"
chcp 65001 >nul
cd /d "%~dp0"
title KORVIL - abrindo
echo ============================================
echo  KORVIL - abrindo no computador
echo ============================================
echo Pasta: %~dp0
echo.

if exist "korvil-kai-pc.pyw" goto :tem_programa
echo Baixando o programa do KORVIL pela primeira vez...
powershell -NoProfile -ExecutionPolicy Bypass -Command "try { Invoke-WebRequest -UseBasicParsing 'https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/computador/korvil-kai-pc.pyw' -OutFile 'korvil-kai-pc.pyw'; exit 0 } catch { Write-Host ('ERRO no download: ' + $_.Exception.Message); exit 1 }"
if exist "korvil-kai-pc.pyw" goto :tem_programa
echo Tentando baixar de outro jeito (curl)...
where curl >nul 2>nul
if errorlevel 1 goto :sem_download
curl -L --fail -o "korvil-kai-pc.pyw" "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/computador/korvil-kai-pc.pyw"
if exist "korvil-kai-pc.pyw" goto :tem_programa
:sem_download
echo.
echo ERRO: nao consegui baixar o programa do KORVIL.
echo Confira a internet e de dois cliques de novo neste arquivo.
echo.
pause
exit /b 1

:tem_programa
echo Programa encontrado: korvil-kai-pc.pyw
echo Procurando o Python (py, python, pythonw)...
echo.

call :tentar py "-3"
if defined KORVIL_RODOU goto :fim
call :tentar python ""
if defined KORVIL_RODOU goto :fim
call :tentar pythonw ""
if defined KORVIL_RODOU goto :fim
call :tentar pyw "-3"
if defined KORVIL_RODOU goto :fim

echo.
echo ERRO: Python nao encontrado neste computador.
echo O KORVIL precisa do Python 3 para abrir no Windows.
echo Vou abrir a pagina de download do Python agora.
echo Instale marcando a opcao "Add python.exe to PATH"
echo e depois de dois cliques neste arquivo de novo.
echo.
start "" "https://www.python.org/downloads/windows/"
pause
exit /b 1

:fim
echo.
echo O KORVIL fechou (codigo !KORVIL_CODIGO!).
echo Se apareceu algum erro aqui em cima, ele e o motivo.
echo Pode fechar esta janela.
echo.
pause
exit /b !KORVIL_CODIGO!

rem ---------------------------------------------------------------
rem :tentar NOME "ARGS" - testa se o Python existe de verdade
rem (ignora o atalho vazio da Microsoft Store) e roda o KORVIL
rem visivel nesta janela, mostrando qualquer erro.
:tentar
set "NOME=%~1"
set "ARGS=%~2"
where %NOME% >nul 2>nul
if errorlevel 1 (
  echo - %NOME%: nao encontrado.
  goto :eof
)
%NOME% %ARGS% --version >nul 2>nul
if errorlevel 1 (
  echo - %NOME%: encontrado, mas nao respondeu ^(atalho vazio da loja?^). Pulando.
  goto :eof
)
for /f "delims=" %%V in ('%NOME% %ARGS% --version 2^>^&1') do echo - %NOME%: %%V
echo.
echo Abrindo o KORVIL com %NOME%... ^(a borda azul neon e o Kai
echo aparecem na tela; esta janela fica aberta mostrando tudo^)
echo.
if /i "%NOME%"=="pythonw" goto :rodar_esperando
if /i "%NOME%"=="pyw" goto :rodar_esperando
%NOME% %ARGS% "%~dp0korvil-kai-pc.pyw" %KORVIL_ARGS%
set "KORVIL_CODIGO=!errorlevel!"
set "KORVIL_RODOU=1"
goto :eof
:rodar_esperando
start /wait "" %NOME% %ARGS% "%~dp0korvil-kai-pc.pyw" %KORVIL_ARGS%
set "KORVIL_CODIGO=!errorlevel!"
set "KORVIL_RODOU=1"
goto :eof
