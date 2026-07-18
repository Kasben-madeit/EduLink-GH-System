@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

set "EDULINK_VERSION=1.0.7"
if exist "%~dp0CLIENT_VERSION.txt" (
    for /f "usebackq delims=" %%V in ("%~dp0CLIENT_VERSION.txt") do (
        set "EDULINK_VERSION=%%V"
    )
)

title EduLink GH v%EDULINK_VERSION%

set "ROOT=%CD%"
set "FRONTEND=%ROOT%\app"
set "LOGS=%ROOT%\logs"
set "TOOLS=%LOCALAPPDATA%\EduLinkGH\tools"
set "RUNTIME_ENV=%TOOLS%\runtime-env.cmd"
set "TOOL_LOG=%TOOLS%\tool-setup.log"
set "FRONTEND_LOG=%LOGS%\frontend.log"
set "SERVER_FILE=%ROOT%\CENTRAL_SERVER_URL.txt"
set "EDULINK_API_BASE_URL=http://YOUR_SERVER_IP:8088/api"

if exist "%SERVER_FILE%" (
    set /p "EDULINK_API_BASE_URL="<"%SERVER_FILE%"
)

if not exist "%LOGS%" mkdir "%LOGS%"

echo.
echo ==========================================
echo          EduLink GH Client v%EDULINK_VERSION%
echo ==========================================
echo.
echo Application folder:
echo   %ROOT%
echo.
echo Preparing EduLink GH v%EDULINK_VERSION%...

if not exist "%FRONTEND%\pom.xml" (
    echo.
    echo ERROR: The application files are incomplete.
    echo Extract the complete ZIP into a fresh folder.
    goto :FAILED
)

powershell.exe ^
    -NoProfile ^
    -ExecutionPolicy Bypass ^
    -File "%ROOT%\PREPARE_SHARED_TOOLS.ps1" ^
    -ProjectRoot "%ROOT%"

if errorlevel 1 (
    echo.
    echo ERROR: Java or Maven could not be prepared.
    if exist "%TOOL_LOG%" start "" notepad.exe "%TOOL_LOG%"
    goto :FAILED
)

if not exist "%RUNTIME_ENV%" (
    echo.
    echo ERROR: The shared tool configuration was not created.
    goto :FAILED
)

call "%RUNTIME_ENV%"

if not defined JAVA_HOME (
    echo.
    echo ERROR: Java was not configured.
    goto :FAILED
)

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo.
    echo ERROR: The selected Java installation is incomplete.
    goto :FAILED
)

if not exist "%JAVA_HOME%\bin\javac.exe" (
    echo.
    echo ERROR: A complete Java Development Kit is required.
    goto :FAILED
)

if not defined MVN_CMD (
    echo.
    echo ERROR: Maven was not configured.
    goto :FAILED
)

if not exist "%MVN_CMD%" (
    echo.
    echo ERROR: The selected Maven installation is incomplete.
    goto :FAILED
)

echo Opening EduLink GH v%EDULINK_VERSION%...

del /q "%FRONTEND_LOG%" >nul 2>&1

call "%MVN_CMD%" ^
    -f "%FRONTEND%\pom.xml" ^
    -q ^
    -DskipTests ^
    org.openjfx:javafx-maven-plugin:0.0.8:run ^
    >> "%FRONTEND_LOG%" 2>&1

if errorlevel 1 (
    echo.
    echo ERROR: EduLink GH v%EDULINK_VERSION% could not open.
    if exist "%FRONTEND_LOG%" start "" notepad.exe "%FRONTEND_LOG%"
    goto :FAILED
)

exit /b 0


:FAILED
echo.
echo EduLink GH v%EDULINK_VERSION% could not open.
echo Press any key to close.
pause >nul
exit /b 1
