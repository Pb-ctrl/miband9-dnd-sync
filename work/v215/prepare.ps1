$ErrorActionPreference="Stop"
if(Test-Path ../module){throw "Use an empty parent directory"}
New-Item -Type Directory -Force classes,stub | Out-Null
Push-Location ..
try{
 java -jar $tool d top.anjao2024.xp2fuckmi.apk -o module
 foreach($f in "patch.py","count.py","refine.py"){python (Join-Path $PSScriptRoot $f); if($LASTEXITCODE){throw $f}}
}finally{Pop-Location}
python upgrade.py
if($LASTEXITCODE){throw "upgrade"}
New-Item -Type Directory -Force ../module/smali/local/dnd,../../outputs | Out-Null
. ./build.ps1
