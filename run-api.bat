@echo off
setlocal EnableExtensions
cd /d "%~dp0"

for %%i in ("%~dp0..\..\entrega-ja-frontend\entrega-frontend") do set "WEB_DIR=%%~fi"
set "API_URL=http://localhost:8080/api/health"
set "WEB_URL=http://localhost:5173"

echo ===============================================================
echo   EntregaJa - ambiente de desenvolvimento sem Docker
echo   API ......: http://localhost:8080   banco H2 em .\data
echo   Front-end: http://localhost:5173
echo ===============================================================
echo.

rem ---------------------------------------------------------------
rem  Validacoes
rem ---------------------------------------------------------------
if not exist "mvnw.cmd" (
    echo ERRO: mvnw.cmd nao encontrado. Execute este arquivo na pasta do projeto.
    pause
    exit /b 1
)

if not exist "%WEB_DIR%\package.json" (
    echo ERRO: front-end nao encontrado em:
    echo   %WEB_DIR%
    echo Mantenha as pastas entrega-ja-backend e entrega-ja-frontend lado a lado.
    pause
    exit /b 1
)

where npm >nul 2>nul
if errorlevel 1 (
    echo ERRO: Node.js/npm nao encontrado. Instale o Node.js 20 ou superior.
    pause
    exit /b 1
)

if not exist "%WEB_DIR%\node_modules" (
    echo Instalando as dependencias do front-end na primeira execucao...
    pushd "%WEB_DIR%"
    call npm install
    if errorlevel 1 (
        popd
        echo ERRO: falha ao instalar as dependencias do front-end.
        pause
        exit /b 1
    )
    popd
)

call :isListening 8080
if errorlevel 1 (set "START_API=1") else (set "START_API=0")
call :isListening 5173
if errorlevel 1 (set "START_WEB=1") else (set "START_WEB=0")

rem ---------------------------------------------------------------
rem  Back-end
rem ---------------------------------------------------------------
if "%START_API%"=="1" (
    echo [1/3] Iniciando a API...
    start "EntregaJa API" /B /D "%~dp0" cmd /c "mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev"
    call :waitForUrl "%API_URL%" 180
    if errorlevel 1 (
        echo       AVISO: a API nao respondeu em 3 minutos. Confira os logs acima.
    ) else (
        echo       API pronta.
    )
) else (
    echo [1/3] Porta 8080 em uso: reaproveitando a API que ja esta rodando.
)

rem ---------------------------------------------------------------
rem  Front-end
rem ---------------------------------------------------------------
if "%START_WEB%"=="1" (
    echo [2/3] Iniciando o front-end...
) else (
    echo [2/3] Porta 5173 em uso: reaproveitando o front-end que ja esta rodando.
)

echo [3/3] Abrindo o navegador quando o front-end responder...
start "" powershell -NoProfile -WindowStyle Hidden -Command "$u='%WEB_URL%'; for($i=0;$i -lt 90;$i++){ try{ Invoke-WebRequest $u -UseBasicParsing -TimeoutSec 2 | Out-Null; break }catch{ Start-Sleep -Seconds 1 } }; Start-Process $u"
echo.

if "%START_WEB%"=="1" (
    echo Pressione Ctrl+C para encerrar a API e o front-end.
    echo.
    pushd "%WEB_DIR%"
    call npm run dev
    popd
    if "%START_API%"=="1" (
        call :killPort 8080
    )
) else (
    echo Pressione qualquer tecla para fechar esta janela.
    echo Os servicos que ja estavam ativos continuam rodando.
    pause >nul
)

endlocal
exit /b 0

rem ---------------------------------------------------------------
rem  Rotinas auxiliares
rem ---------------------------------------------------------------

:isListening
for /f "tokens=*" %%l in ('netstat -ano ^| findstr /rc:":%~1 .*LISTENING"') do exit /b 0
exit /b 1

:waitForUrl
setlocal EnableDelayedExpansion
set /a _tries=%~2
for /l %%i in (1,1,%_tries%) do (
    curl -s -f -o nul --max-time 2 "%~1" >nul 2>nul
    if not errorlevel 1 (
        endlocal & exit /b 0
    )
    ping -n 2 127.0.0.1 >nul
)
endlocal & exit /b 1

:killPort
for /f "tokens=5" %%p in ('netstat -ano ^| findstr /rc:":%~1 .*LISTENING"') do taskkill /F /PID %%p >nul 2>nul
exit /b 0
