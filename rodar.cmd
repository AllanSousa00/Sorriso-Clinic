@echo off
setlocal EnableExtensions
cd /d "%~dp0"
set "JAVA_BIN=java"
set "JAVAC_BIN=javac"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" if exist "%JAVA_HOME%\bin\javac.exe" (
  set "JAVA_BIN=%JAVA_HOME%\bin\java.exe"
  set "JAVAC_BIN=%JAVA_HOME%\bin\javac.exe"
)
set "M2=%USERPROFILE%\.m2\repository\org\openjfx"
set "FX_DIR=%CD%\.javafx"
if not exist "%FX_DIR%" mkdir "%FX_DIR%"

for %%M in (base graphics controls fxml) do (
  for %%F in ("%M2%\javafx-%%M\17.0.19\javafx-%%M-17.0.19.jar" "%M2%\javafx-%%M\17.0.19\javafx-%%M-17.0.19-win.jar") do (
    if exist "%%~F" copy /Y "%%~F" "%FX_DIR%\" >nul
  )
)
if not exist "%FX_DIR%\javafx-controls-17.0.19.jar" (
  echo JavaFX 17.0.19 nao foi encontrado em %M2%.
  echo Instale os jars JavaFX ou defina uma pasta .javafx com os modulos necessarios.
  exit /b 1
)

if not exist "out" mkdir out
"%JAVAC_BIN%" --module-path "%FX_DIR%" --add-modules javafx.controls,javafx.fxml -d out src\br\com\sorrisoclinic\*.java
if errorlevel 1 exit /b 1
if not exist "out\br\com\sorrisoclinic" mkdir "out\br\com\sorrisoclinic"
copy /Y src\br\com\sorrisoclinic\app.css out\br\com\sorrisoclinic\ >nul
"%JAVA_BIN%" --module-path "%FX_DIR%" --add-modules javafx.controls,javafx.fxml -cp out br.com.sorrisoclinic.Main
endlocal
