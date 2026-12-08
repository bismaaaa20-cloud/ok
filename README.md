# bsblox Android

**bsblox** is a native Android Luau editor and standalone scripting sandbox built with Kotlin and C++.

## Included
- Dark Glass Android interface
- Luau code editor
- Native Luau compiler and VM fetched from the official Luau project during CMake configuration
- Execute button and output console
- Local script save/open manager
- Three-second VM execution deadline
- ARM64 Android build target

## Build
1. Open this repository in Android Studio, or run the included GitHub Actions workflow.
2. Use JDK 17, Android SDK 35, NDK 27.2.12479018, and CMake 3.22.1.
3. Build the debug variant with `gradle :app:assembleDebug`.

GitHub Actions uploads `bsblox-debug-apk` as a workflow artifact.

## Runtime scope and safety
The app embeds the standalone Luau VM. It does **not** attach to Roblox, inject code into Roblox, expose Roblox game objects, or bypass anti-cheat. APIs such as `game`, `workspace`, `Instance`, and Roblox executor functions are not provided. Scripts run only inside the app's separate Luau sandbox.

The VM uses Luau's sandbox helpers and a three-second execution timeout. This is a starter implementation, not a hardened multi-tenant sandbox. Do not execute code from untrusted sources.

## Luau attribution
Luau is an open-source scripting language by Roblox and is distributed under the MIT License. Source: https://github.com/luau-lang/luau
