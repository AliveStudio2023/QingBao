param([string]$Platform="$env:ANDROID_HOME\platforms\android-35",[string]$Tools="$env:ANDROID_HOME\build-tools\35.0.0",[string]$Build="$PSScriptRoot\build")
$ErrorActionPreference="Stop"
function Invoke-BuildTool($exe){ & $exe @args; if($LASTEXITCODE){throw "$exe failed"} }
$jar=Join-Path $Platform android.jar
$bin=Join-Path $env:JAVA_HOME bin
$classes=Join-Path $Build ("classes-"+[guid]::NewGuid())
New-Item -ItemType Directory -Force $classes | Out-Null
Push-Location $Build
try {
$src=(Get-ChildItem "$PSScriptRoot\src\*.java").FullName
Invoke-BuildTool "$bin\javac.exe" -encoding UTF-8 -source 8 -target 8 -bootclasspath "$jar;$Tools\core-lambda-stubs.jar" -d $classes @src
Invoke-BuildTool "$bin\jar.exe" cf code.jar -C $classes .
Invoke-BuildTool "$bin\java.exe" -cp "$Tools\lib\d8.jar" com.android.tools.r8.D8 --lib $jar --min-api 26 --output . code.jar
Invoke-BuildTool "$Tools\aapt2.exe" link -I $jar --manifest "$PSScriptRoot\AndroidManifest.xml" -o base.apk
Invoke-BuildTool "$Tools\aapt.exe" add base.apk classes.dex
Invoke-BuildTool "$Tools\zipalign.exe" -f 4 base.apk aligned.apk
if(!(Test-Path local.jks)){
Invoke-BuildTool "$bin\keytool.exe" -genkeypair -alias local -keystore local.jks -storepass android -keypass android -keyalg RSA -keysize 3072 -validity 10000 -dname CN=LocalNotice
}
Invoke-BuildTool "$bin\java.exe" -jar "$Tools\lib\apksigner.jar" sign --ks local.jks --ks-pass pass:android --out QingBao.apk aligned.apk
Invoke-BuildTool "$bin\java.exe" -jar "$Tools\lib\apksigner.jar" verify --verbose QingBao.apk
} finally { Pop-Location }

