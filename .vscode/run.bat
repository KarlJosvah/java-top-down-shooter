@echo off
cd /d "%~dp0.."

echo Cleaning build directory...
if exist bin rd /s /q bin
mkdir bin

echo Compiling ...
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp "lib/*" -d bin/ --source-path ./src/ @sources.txt
if errorlevel 1 (
	del sources.txt
	echo Compilation failed.
	exit /b 1
)
del sources.txt

java -Djava.library.path="lib" -cp ".;bin/;lib/*" root.Main
