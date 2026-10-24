# Setup Guide

## Prerequisites
- Windows 11 (current environment)
- JDK 17 (Eclipse Adoptium/Temurin recommended)
- Android SDK command-line tools
- Git for Windows
- Android device or emulator (for testing)

## Install JDK 17
```powershell
winget install --id EclipseAdoptium.Temurin.17.JDK -e
# Or download from https://adoptium.net/
```
Set `JAVA_HOME` to JDK 17 installation directory.

## Install Android SDK (cmdline-tools)
1. Download command-line tools from [Android Developer site](https://developer.android.com/studio#command-tools)
2. Extract to `C:\Users\<user>\AppData\Local\Android\Sdk\cmdline-tools\latest\`
3. Install packages:
```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:PATH += ";$env:ANDROID_HOME\cmdline-tools\latest\bin;$env:ANDROID_HOME\platform-tools"

sdkmanager "platform-tools" "build-tools;35.0.0" "platforms;android-35" "ndk;29.0.14206865" "cmdline-tools;latest"
```
Adjust versions as needed.

## Install Git
```powershell
winget install --id Git.Git -e
```

## Environment Variables (PowerShell profile or system)
```powershell
[System.Environment]::SetEnvironmentVariable('JAVA_HOME','C:\Program Files\Eclipse Adoptium\jdk-17.x.x-hotspot','User')
[System.Environment]::SetEnvironmentVariable('ANDROID_HOME',"$env:LOCALAPPDATA\Android\Sdk",'User')
[System.Environment]::SetEnvironmentVariable('ANDROID_SDK_ROOT',"$env:LOCALAPPDATA\Android\Sdk",'User')
```

## Clone/Setup MAT
```powershell
cd D:\MAT
# Project structure will be created in Milestone 2
```

## Build (after Milestone 2)
```powershell
./gradlew assembleDebug
```

## Troubleshooting
- If AGP/Gradle issues, ensure JDK 17 is used
- For NDK builds, ensure NDK version matches
- On Windows, use long paths if needed
- Check `docs/COMPATIBILITY_REPORT.md` for known issues
