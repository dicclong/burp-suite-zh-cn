@echo off
rem 仅挂载汉化 Agent 的启动示例（不含任何激活组件）
rem 用法: launch-example.bat "C:\path\to\burpsuite_community.jar"
setlocal
if "%~1"=="" (
  echo 用法: %~nx0 "Burp Suite 的 jar 路径"
  exit /b 1
)
set "ROOT=%~dp0.."
set "AGENT=%ROOT%\lib\SwingLocale.jar"
set "DICT=%ROOT%\dictionary\cn.txt"
if not exist "%AGENT%" (
  echo [ERROR] 未找到 %AGENT%，请先运行 scripts\build.ps1 或从 Releases 下载 SwingLocale.jar 放到 lib 目录。
  exit /b 1
)
java -javaagent:"%AGENT%=%DICT%" -jar %*
endlocal