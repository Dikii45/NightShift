@echo off
rem Double-click: builds the web version of the game and opens it in the browser (http://127.0.0.1:8090).
rem Keep this window open while playing: it is the server. Close it to stop the server.
rem (Only Latin letters here on purpose: cmd.exe misreads Cyrillic inside .bat files.)
cd /d "%~dp0"

echo Building the web version... The first time takes about a minute.
rem full path: on some PCs cmd does not run programs from the current folder by bare name
call "%~dp0gradlew.bat" :web:gdx_teavm_web_js_build
if errorlevel 1 (
    echo.
    echo Build FAILED. Send a screenshot of this window.
    pause
    exit /b 1
)

rem jwebserver is a tiny web server that comes with Java 18+, it lies next to java.exe
set "JWEB="
for /f "delims=" %%i in ('where java 2^>nul') do if not defined JWEB set "JWEB=%%~dpijwebserver.exe"
if not exist "%JWEB%" set "JWEB=%JAVA_HOME%\bin\jwebserver.exe"
if not exist "%JWEB%" (
    echo jwebserver.exe not found. It comes with Java 18 or newer.
    pause
    exit /b 1
)

echo.
echo The game: http://127.0.0.1:8090
echo To stop: close this window or press Ctrl+C.
rem open the browser a couple of seconds later, when the server is already up
if not defined NO_BROWSER start "" cmd /c "timeout /t 2 >nul & start http://127.0.0.1:8090"
"%JWEB%" -p 8090 -b 127.0.0.1 -d "%~dp0web\build\dist\js\webapp"
pause
