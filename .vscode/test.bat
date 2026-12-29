@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0.."

if exist bin-test rd /s /q bin-test
mkdir bin-test

echo Compiling the game and its tests...
dir /s /b src\*.java test\*.java > sources-test.txt
javac -encoding UTF-8 -cp "lib/test/*" -d bin-test/ @sources-test.txt
if errorlevel 1 (
	del sources-test.txt
	echo Compilation failed.
	exit /b 1
)
del sources-test.txt

rem Every file ending with Test.java is run: test\config\ConfigTest.java is the class config.ConfigTest
set "classes="
for /r test %%f in (*Test.java) do (
	set "class=%%f"
	set "class=!class:%CD%\test\=!"
	set "class=!class:.java=!"
	set "classes=!classes! !class:\=.!"
)
java -cp "bin-test/;lib/test/*" org.junit.runner.JUnitCore%classes%
exit /b %errorlevel%
