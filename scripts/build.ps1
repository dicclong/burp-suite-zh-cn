# 构建 SwingLocale.jar（要求 JDK 17+）
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$build = Join-Path $root 'build'
$lib = Join-Path $root 'lib'
$outJar = Join-Path $lib 'SwingLocale.jar'

if (Test-Path -LiteralPath $build) { Remove-Item -LiteralPath $build -Recurse -Force }
New-Item -ItemType Directory -Path $build, $lib -Force | Out-Null

$javac = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\javac.exe' } else { 'javac.exe' }
$jar = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\jar.exe' } else { 'jar.exe' }
if (-not (Test-Path -LiteralPath $javac)) { $javac = 'javac'; $jar = 'jar' }

& $javac --release 17 -encoding UTF-8 -d $build (Join-Path $root 'src\SwingLocale.java')
if ($LASTEXITCODE -ne 0) { throw 'javac 编译失败' }

$manifest = Join-Path $root 'build-manifest.mf'
@"
Manifest-Version: 1.0
Premain-Class: SwingLocale
Main-Class: SwingLocale
"@ | Set-Content -LiteralPath $manifest -Encoding ASCII

& $jar cfm $outJar $manifest -C $build .
if ($LASTEXITCODE -ne 0) { throw 'jar 打包失败' }
Remove-Item -LiteralPath $manifest -Force
Write-Host "已生成: $outJar"