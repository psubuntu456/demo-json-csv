@echo off
where mvn >nul 2>nul
if %ERRORLEVEL%==0 (
  mvn %*
  exit /b %ERRORLEVEL%
)
echo Please run mvn if installed or use a Unix shell with the provided mvnw script.
exit /b 1
