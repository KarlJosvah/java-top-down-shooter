@echo off
setlocal enabledelayedexpansion

rem Ensure logs and logs/old directories exist
if not exist "logs" mkdir "logs"
if not exist "logs\old" mkdir "logs\old"

rem Keep only the 10 most recent log files in logs/ and move older ones to logs/old/
powershell -Command "Get-ChildItem -Path 'logs' -File -Filter '*.log' | Sort-Object LastWriteTime -Descending | Select-Object -Skip 10 | Move-Item -Destination 'logs/old/' -Force"

rem Format timestamp YYYY-MM-DD_HH-MM-SS for the log filename
for /f "tokens=2 delims==" %%a in ('wmic os get localdatetime /value 2^>nul') do set "dt=%%a"
if defined dt (
	set "log_file=logs\build_%dt:~0,4%-%dt:~4,2%-%dt:~6,2%_%dt:~8,2%-%dt:~10,2%-%dt:~12,2%.log"
) else (
	rem Fallback formatting using DATE and TIME
	set "curr_date=%DATE:/=-%"
	set "curr_date=%curr_date: =%"
	set "curr_time=%TIME::=-%"
	set "curr_time=%curr_time: =0%"
	set "log_file=logs\build_!curr_date!_!curr_time:~0,8!.log"
)

rem Initialize log file
powershell -Command "[System.IO.File]::WriteAllText('%log_file%', '=== Build Started %DATE% %TIME% ===' + [Environment]::NewLine, [System.Text.Encoding]::UTF8)"

rem Record overall start time
set "script_start=%TIME%"

echo Cleaning build directory...
if exist bin rd /s /q bin
mkdir bin

echo Compiling ...
dir /s /b src\*.java > sources.txt

rem Record compilation start time
set "compile_start=%TIME%"

powershell -Command "$OutputEncoding = [System.Text.Encoding]::UTF8; $PSDefaultParameterValues['Out-File:Encoding'] = 'utf8'; cmd /c 'javac -encoding UTF-8 -cp \"lib/*;bin/\" -d bin/ --source-path ./src/ @sources.txt 2>&1' | Tee-Object -FilePath '%log_file%' -Append; exit $LASTEXITCODE"
set "compile_error=%ERRORLEVEL%"
del sources.txt

rem Record compilation end time
set "compile_end=%TIME%"

rem Parse and calculate compilation time
call :parse_time "%compile_start%" c_start_ms
call :parse_time "%compile_end%" c_end_ms
call :calc_diff %c_start_ms% %c_end_ms% compile_elapsed
call :format_time %compile_elapsed% compile_fmt

rem Check if compilation failed
if %compile_error% neq 0 (
	echo.
	echo ========================================
	echo Compilation failed in %compile_fmt%!
	echo Check %log_file% for details.
	echo ========================================
	powershell -Command "Add-Content -Path '%log_file%' -Value '=== Compilation Failed ===' -Encoding UTF8"
	exit /b %compile_error%
)

echo Executing ...

rem Record execution start time
set "exec_start=%TIME%"

powershell -Command "$OutputEncoding = [System.Text.Encoding]::UTF8; $PSDefaultParameterValues['Out-File:Encoding'] = 'utf8'; cmd /c 'java -Djava.library.path=\"lib\" -cp \".;bin/;lib/*\" engine.Main 2>&1' | Tee-Object -FilePath '%log_file%' -Append; exit $LASTEXITCODE"

rem Record execution end time
set "exec_end=%TIME%"
set "script_end=%TIME%"

rem Parse and calculate execution time
call :parse_time "%exec_start%" e_start_ms
call :parse_time "%exec_end%" e_end_ms
call :calc_diff %e_start_ms% %e_end_ms% exec_elapsed
call :format_time %exec_elapsed% exec_fmt

rem Parse and calculate total time
call :parse_time "%script_start%" s_start_ms
call :parse_time "%script_end%" s_end_ms
call :calc_diff %s_start_ms% %s_end_ms% total_elapsed
call :format_time %total_elapsed% total_fmt

echo.
echo ========================================
echo Compilation time : %compile_fmt%
echo Execution time   : %exec_fmt%
echo Total time       : %total_fmt%
echo Output logged to : %log_file%
echo ========================================

powershell -Command "Add-Content -Path '%log_file%' -Value '=== Build Finished Successfully in %total_fmt% ===' -Encoding UTF8"

exit /b 0

:parse_time
set "t=%~1"
set "t=%t: =0%"
for /f "tokens=1-4 delims=:.," %%a in ("!t!") do (
	set /a "h=1%%a%%100, m=1%%b%%100, s=1%%c%%100, ms=1%%d%%100"
)
set /a "%2=(h*360000) + (m*6000) + (s*100) + ms"
exit /b 0

:calc_diff
set "start_ms=%1"
set "end_ms=%2"
if %end_ms% lss %start_ms% set /a "end_ms+=8640000"
set /a "%3=end_ms - start_ms"
exit /b 0

:format_time
set /a "tot_sec=%1 / 100"
set /a "mins=tot_sec / 60"
set /a "secs=tot_sec %% 60"
if %mins% gtr 0 (
	set "%2=%mins%m%secs%s"
) else (
	set "%2=%secs%s"
)
exit /b 0