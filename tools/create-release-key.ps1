# Legt einmalig den Schlüssel an, mit dem jede veröffentlichte Version signiert wird. Ablauf: docs/release.md
param([string]$Folder = "$HOME\gym-signatur", [switch]$NoClipboard)
$ErrorActionPreference = 'Stop'

$keystore = Join-Path $Folder 'gym-release.jks'
$passwordFile = Join-Path $Folder 'passwort.txt'
# Ein neuer Schlüssel macht Updates für alle unmöglich, deshalb wird nie einer überschrieben.
if ((Test-Path $keystore) -or (Test-Path $passwordFile)) { throw "In $Folder liegt schon ein Schlüssel. Es wurde nichts geändert." }

$keytool = 'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe'
if (-not (Test-Path $keytool)) { throw "keytool fehlt: $keytool" }

$bytes = New-Object byte[] 24
$random = [Security.Cryptography.RandomNumberGenerator]::Create()
$random.GetBytes($bytes)
$password = ([BitConverter]::ToString($bytes) -replace '-', '').ToLower()

New-Item -ItemType Directory -Force $Folder | Out-Null
$env:GYM_KEY_PASSWORD = $password
try {
    # 10000 Tage, rund 27 Jahre. Danach wären keine Updates mehr möglich.
    & $keytool -genkeypair -storetype PKCS12 -keystore $keystore -alias gym -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=Gym' '-storepass:env' GYM_KEY_PASSWORD
    if ($LASTEXITCODE -ne 0) { throw 'keytool ist fehlgeschlagen.' }
} finally {
    Remove-Item Env:GYM_KEY_PASSWORD
}
[IO.File]::WriteAllText($passwordFile, $password)

Write-Host "Fertig: $Folder"
Write-Host 'Kopiere diesen Ordner jetzt an zwei weitere Orte, zum Beispiel USB-Stick und Passwortmanager.'
if ($NoClipboard) { return }

Set-Clipboard ([Convert]::ToBase64String([IO.File]::ReadAllBytes($keystore)))
Read-Host 'Zwischenablage: KEYSTORE_BASE64. Bei GitHub einfügen, dann hier Enter'
Set-Clipboard $password
Read-Host 'Zwischenablage: KEYSTORE_PASSWORD. Bei GitHub einfügen, dann hier Enter'
Set-Clipboard ' '
Write-Host 'Die Zwischenablage ist wieder leer.'
