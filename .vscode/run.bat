@echo off
cd /d "%~dp0.."

if not exist bin mkdir bin

rem Each launch has its own build folder, so several games can run at the same time
:pick
set "OUT=bin\run-%RANDOM%%RANDOM%"
mkdir "%OUT%" 2>nul || goto pick

echo Compiling ...
dir /s /b src\*.java > "%OUT%\sources.txt"
javac -encoding UTF-8 -d "%OUT%" --source-path ./src/ @"%OUT%\sources.txt"
if errorlevel 1 (
	rd /s /q "%OUT%"
	echo Compilation failed.
	exit /b 1
)

java -cp "%OUT%" root.Main

rd /s /q "%OUT%"
