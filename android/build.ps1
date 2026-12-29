# Buduje obie aplikacje przez Gradle i kopiuje je do folderu Planer
Set-Location $PSScriptRoot
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr' }
.\gradlew.bat assembleDebug --console=plain -q
if ($LASTEXITCODE -ne 0) { throw "blad budowania, kod $LASTEXITCODE" }
Copy-Item app\build\outputs\apk\debug\app-debug.apk ..\Planer.apk -Force
Copy-Item wear\build\outputs\apk\debug\wear-debug.apk ..\Planer-zegarek.apk -Force
"APK gotowe: Planer.apk i Planer-zegarek.apk"