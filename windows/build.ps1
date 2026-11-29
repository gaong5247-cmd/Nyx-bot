$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
function Run([string]$Exe, [string[]]$ArgList) {
    & $Exe @ArgList
    if ($LASTEXITCODE -ne 0) { throw "$Exe failed ($LASTEXITCODE)" }
}
$build = Join-Path (Get-Location) "build/windows-preview"
if (Test-Path $build) { Remove-Item -Recurse -Force $build }
$classes = Join-Path $build "classes"
$inputDir = Join-Path $build "input"
$out = Join-Path $build "portable"
New-Item -ItemType Directory -Force $classes,$inputDir,$out | Out-Null
$core = "app/src/main/java/com/nyx/bot"
$src = @("$core/Catalog.java", "$core/RoomGate.java", "$core/Engine.java", "$core/LocalFeatures.java", "$core/PaperMarket.java", "$core/MiniJson.java", "$core/OptionalServices.java")
$src += @(Get-ChildItem -Path windows/src -Filter *.java -Recurse | ForEach-Object FullName)
$src += @("tests/CoreTest.java", "windows/tests/DesktopTest.java", "windows/tests/FeatureTest.java", "windows/tests/ProviderTest.java")
Run javac (@("-encoding","UTF-8","--release","17","-d",$classes) + $src)
Run java @("-ea","-cp",$classes,"com.nyx.bot.CoreTest")
Run java @("-ea","-cp",$classes,"com.nyx.bot.DesktopTest")
Run java @("-ea","-cp",$classes,"com.nyx.bot.FeatureTest")
Run java @("-ea","-cp",$classes,"com.nyx.bot.ProviderTest")
Remove-Item "$classes/com/nyx/bot/CoreTest.class","$classes/com/nyx/bot/DesktopTest.class","$classes/com/nyx/bot/FeatureTest.class","$classes/com/nyx/bot/ProviderTest.class"
$jarPath = Join-Path $inputDir "nyx.jar"
Run jar @("--create","--file",$jarPath,"--main-class","com.nyx.bot.DesktopMain","-C",$classes,".")
Run jpackage @("--type","app-image","--name","NyxBot","--app-version","0.4.1","--input",$inputDir,"--main-jar","nyx.jar","--main-class","com.nyx.bot.DesktopMain","--dest",$out,"--vendor","Nyx")
$exe = Join-Path $out "NyxBot/NyxBot.exe"
if (-not (Test-Path $exe)) { throw "Missing NyxBot.exe" }
if (-not (Test-Path (Join-Path $out "NyxBot/runtime"))) { throw "Missing bundled runtime" }
Copy-Item windows/README.md (Join-Path $out "NyxBot/README.md")
Compress-Archive -Path (Join-Path $out "NyxBot") -DestinationPath (Join-Path $build "NyxBot-Windows-x64.zip") -Force
Write-Host "Portable package created: $build/NyxBot-Windows-x64.zip"
