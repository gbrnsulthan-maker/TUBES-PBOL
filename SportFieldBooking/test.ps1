$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/build.ps1"
if (!$?) { throw 'Build gagal.' }
Set-Location $PSScriptRoot
$tests = Get-ChildItem 'src/test/java' -Recurse -Filter '*.java' | ForEach-Object { '"' + $_.FullName.Replace('\','/') + '"' }
[IO.File]::WriteAllLines("$PSScriptRoot/build/test-sources.txt", $tests)
$testOutput = Join-Path $PSScriptRoot ('build/tests-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory $testOutput | Out-Null
& "$jdk/bin/javac.exe" --release 21 -encoding UTF-8 -cp 'build/classes;libs/*' -d $testOutput '@build/test-sources.txt'
if ($LASTEXITCODE -ne 0) { throw 'Test compilation gagal.' }
foreach ($test in @('IntegrationTest','RestoredFeaturesTest','ReservationPanelTest','ReportPanelTest','BaselineSmokeTest','AuthUiTest')) {
    & "$jdk/bin/java.exe" --enable-native-access=ALL-UNNAMED -cp "$testOutput;build/classes;libs/*" "com.sportfield.$test"
    if ($LASTEXITCODE -ne 0) { throw "$test gagal." }
}
