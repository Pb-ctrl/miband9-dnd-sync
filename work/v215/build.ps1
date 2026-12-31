$ErrorActionPreference="Stop"
$android="$bt\..\..\platforms\android-35\android.jar"
javac --release 8 -d stub XposedInterface.java XposedModule.java
javac -encoding UTF-8 --release 8 -cp "$android;stub" -d classes Probe.java Recovery.java Journal.java PhoneSync.java BandHook.java BandReceiver.java Flow.java BandFirst.java
if($LASTEXITCODE){throw "java"}
jar cf helper.jar -C classes .
& "$bt\d8.bat" --lib $android --classpath stub --min-api 33 --output probe.zip helper.jar
if($LASTEXITCODE){throw "dex"}
java -jar $tool d -r probe.zip -o helper -f
Copy-Item helper/smali/local/dnd/*.smali ../module/smali/local/dnd/ -Force
java -jar $tool b ../module -o unsigned.apk
if($LASTEXITCODE){throw "build"}
& "$bt\zipalign.exe" -f 4 unsigned.apk aligned.apk
& "$bt\apksigner.bat" sign --ks "$HOME\.android\debug.keystore" --ks-pass pass:android --out ../../outputs/DND-2.1.5.apk aligned.apk
& "$bt\apksigner.bat" verify ../../outputs/DND-2.1.5.apk
if($LASTEXITCODE){throw "signature"}
