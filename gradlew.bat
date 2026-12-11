@echo off
rem Kira Gradle Wrapper launcher.
rem The wrapper JAR is generated in CI with `gradle wrapper` or by running `gradle wrapper` once locally.
setlocal

set "APP_HOME=%~dp0"
set "CLASSPATH=%APP_HOME%gradle\wrapper\gradle-wrapper.jar"

if not exist "%CLASSPATH%" (
    echo Gradle wrapper JAR not found: %CLASSPATH% 1>&2
    echo Run 'gradle wrapper --gradle-version 8.9' to generate it, or use the GitHub Actions workflow. 1>&2
    exit /b 1
)

java -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
endlocal
