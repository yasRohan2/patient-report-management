@REM ----------------------------------------------------------------------------
@REM Maven Start Up Batch script
@REM ----------------------------------------------------------------------------
@echo off
SET MAVEN_PROJECTBASEDIR=%~dp0

IF NOT "%JAVA_HOME%"=="" (
  SET JAVA_EXECUTABLE=%JAVA_HOME%/bin/java
) ELSE (
  SET JAVA_EXECUTABLE=java
)

SET WRAPPER_JAR="%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar"
SET WRAPPER_LAUNCHER=org.apache.maven.wrapper.MavenWrapperMain

%JAVA_EXECUTABLE% -cp %WRAPPER_JAR% %WRAPPER_LAUNCHER% %*
