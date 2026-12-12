@echo off
setlocal
cd /d "%~dp0"

rem Trimmed client run: leaves the compat test mods off the run classpath.
rem Excluded for this run only: Useless Mod + Useless Stretcher, Astral Sorcery +
rem ObserverLib (its prerequisite). They stay in the normal dev runtime.
rem
rem Skip compileTestJava: this client run does not load GameTest classes.
rem Use runGameTestServer to execute GameTests.
rem
rem Keep this file ASCII only: cmd parses batch files in the active OEM
rem codepage, so UTF-8 multi-byte comments break line parsing.

call gradlew.bat runClient -x compileTestJava -PdevSkipCompatMods=true --console=plain %*
set "EXITCODE=%ERRORLEVEL%"

if not "%EXITCODE%"=="0" (
    echo.
    echo runClient (trimmed) failed with exit code %EXITCODE%.
    pause
)

exit /b %EXITCODE%
