@echo off
setlocal
java --enable-native-access=ALL-UNNAMED -jar "%~dp0Bengkel-Client.jar" %*
exit /b %ERRORLEVEL%
