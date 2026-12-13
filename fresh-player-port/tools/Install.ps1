param([string]$Instance = "$PSScriptRoot\..\..")
$ErrorActionPreference = 'Stop'
$jar = Join-Path $PSScriptRoot '..\build\libs\fresh-player-port-forge-1.20.1-0.1.1.jar'
if (!(Test-Path $jar)) { throw 'Build first with ./gradlew.bat -p fresh-player-port packagePort' }
$mods = Join-Path $Instance 'minecraft\mods'
if (!(Test-Path (Join-Path $mods 'player-animation-lib-forge-1.0.2-rc1+1.20.jar'))) { throw 'Player Animator 1.0.2-rc1+1.20 is required.' }
if (!(Test-Path -LiteralPath (Join-Path $Instance 'minecraft\resourcepacks\FA+Player-v1.1.zip'))) { throw 'Place the original FA+Player-v1.1.zip in resourcepacks first.' }
if (Get-ChildItem -LiteralPath $mods -Filter 'fresh-player-port-*.jar' | Where-Object Name -ne (Split-Path $jar -Leaf)) { throw 'Remove the previous Fresh Player Port JAR first.' }
$destination = Join-Path $mods (Split-Path $jar -Leaf)
if (Test-Path $destination) {
    $backup = "$destination.backup-$(Get-Date -Format 'yyyyMMdd-HHmmss')"
    Copy-Item -LiteralPath $destination -Destination $backup
}
Copy-Item -LiteralPath $jar -Destination $destination
Get-FileHash -LiteralPath $destination -Algorithm SHA256 | Format-List
