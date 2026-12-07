$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
& "$PSScriptRoot/build.ps1"
if (!$?) { throw 'Build gagal.' }
$staging = Join-Path $PSScriptRoot ('build/submission-' + [guid]::NewGuid().ToString('N'))
$project = Join-Path $staging 'SportFieldBooking'
New-Item -ItemType Directory -Path $project | Out-Null
# Only Java project files; no web references, JavaFX cache, empty dirs, user database, or build cache.
foreach ($item in @('run.bat','run-demo.bat','build.ps1','test.ps1','package.ps1')) {
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot $item) -Destination $project
}
$libsDest = Join-Path $project 'libs'
New-Item -ItemType Directory -Path $libsDest | Out-Null
foreach ($lib in @('flatlaf-3.4.jar','mysql-connector-j-9.5.0.jar','README.md')) {
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot "libs/$lib") -Destination $libsDest
}
Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src') -Recurse -File | Where-Object { $_.Extension -in @('.java','.sql','.jpg','.jpeg','.png') -or $_.Name -eq 'CREDITS.md' } | ForEach-Object {
    $rel = $_.FullName.Substring($PSScriptRoot.Length + 1)
    $dest = Join-Path $project $rel
    New-Item -ItemType Directory -Path (Split-Path $dest) -Force | Out-Null
    Copy-Item -LiteralPath $_.FullName -Destination $dest
}
Copy-Item -LiteralPath (Join-Path (Split-Path $PSScriptRoot) 'README.md') -Destination $staging
$archive = Join-Path $PSScriptRoot 'build/SportFieldBooking-java.zip'
Compress-Archive -Path "$staging/*" -DestinationPath $archive -Force
$resolvedStaging = (Resolve-Path -LiteralPath $staging).Path
$expectedBuild = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot 'build')) + [IO.Path]::DirectorySeparatorChar
if (!$resolvedStaging.StartsWith($expectedBuild, [StringComparison]::OrdinalIgnoreCase) -or (Get-Item -LiteralPath $staging).LinkType) {
    throw 'Folder staging berada di luar folder build.'
}
Remove-Item -LiteralPath $resolvedStaging -Recurse -Force
Write-Host "PACKAGE OK: $archive"
