param([switch]$Run)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

# Prefer the configured JDK; fall back to PATH and installed Windows JDKs.
$jdkCandidates = @()
if ($env:JAVA_HOME) { $jdkCandidates += $env:JAVA_HOME }
$compiler = Get-Command javac.exe -ErrorAction SilentlyContinue
if ($compiler) { $jdkCandidates += Split-Path (Split-Path $compiler.Source) }
foreach ($folder in @("$env:ProgramFiles/Java", "$env:ProgramFiles/Eclipse Adoptium", "$env:USERPROFILE/.jdks")) {
    if (Test-Path $folder) {
        $jdkCandidates += Get-ChildItem $folder -Directory | Sort-Object Name -Descending | Select-Object -ExpandProperty FullName
    }
}
$jdk = $jdkCandidates | Where-Object {
    (Test-Path "$_/bin/javac.exe") -and (Test-Path "$_/bin/java.exe")
} | Select-Object -First 1
if (!$jdk) { throw 'JDK tidak ditemukan. Atur JAVA_HOME ke folder JDK (bukan JRE).' }
$library = Join-Path $PSScriptRoot 'libs/flatlaf-3.4.jar'
if (!(Test-Path $library)) { throw "Dependency tidak ditemukan: $library" }
$sqlite = Join-Path $PSScriptRoot 'libs/sqlite-jdbc-3.53.1.0.jar'
if (!(Test-Path $sqlite)) { throw "Dependency tidak ditemukan: $sqlite" }
$mysql = Join-Path $PSScriptRoot 'libs/mysql-connector-j-9.5.0.jar'
if (!(Test-Path $mysql)) { throw "Driver MySQL tidak ditemukan: $mysql" }
$classpath = "$library;$mysql;$sqlite"

$build = Join-Path $PSScriptRoot 'build'
$classes = Join-Path $build 'classes'
New-Item -ItemType Directory -Force $build | Out-Null
if (Test-Path $classes) {
    $resolved = (Resolve-Path -LiteralPath $classes).Path
    if ($resolved -ne [IO.Path]::GetFullPath($classes) -or (Get-Item $classes).LinkType) {
        throw 'Folder output tidak aman untuk dibersihkan.'
    }
    Remove-Item -LiteralPath $classes -Recurse -Force
}
New-Item -ItemType Directory $classes | Out-Null
$sources = @(Get-ChildItem 'src/main/java' -Recurse -Filter '*.java' | ForEach-Object {
    '"' + $_.FullName.Replace('\', '/') + '"'
})
if (!$sources.Count) { throw 'Source Java tidak ditemukan.' }
$sourceList = Join-Path $build 'sources.txt'
[IO.File]::WriteAllLines($sourceList, $sources)
& "$jdk/bin/javac.exe" --release 21 -encoding UTF-8 -cp $classpath -d $classes "@$sourceList"
if ($LASTEXITCODE -ne 0) { throw "Kompilasi gagal (exit $LASTEXITCODE). Aplikasi tidak dijalankan." }
if (Test-Path 'src/main/resources') {
    Copy-Item -Path 'src/main/resources/*' -Destination $classes -Recurse -Force
}
Write-Host "BUILD OK: $($sources.Count) source files; JDK: $jdk"
if ($Run) {
    & "$jdk/bin/java.exe" --enable-native-access=ALL-UNNAMED -cp "$classes;$classpath" com.sportfield.Main
    if ($LASTEXITCODE -ne 0) { throw "Aplikasi gagal (exit $LASTEXITCODE)." }
}
