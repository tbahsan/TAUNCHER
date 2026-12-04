@if "%DEBUG%"=="" @echo off
@rem Gradle start up script for Windows — Tauncher's compact wrapper launcher.
@rem Same contract as the official gradlew.bat; when convenient regenerate the
@rem official one with "gradle wrapper --gradle-version 9.9.3" and commit it.
setlocal
set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.
set APP_HOME=%DIRNAME%
set CLASSPATH=%APP_HOME%gradle\wrapper\gradle-wrapper.jar

set JAVA_EXE=java.exe
if defined JAVA_HOME set JAVA_EXE=%JAVA_HOME%\bin\java.exe

"%JAVA_EXE%" -Xmx64m -Xms64m -Dorg.gradle.appname=gradlew -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
endlocal