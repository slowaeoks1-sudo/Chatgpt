# Airthz — native Minecraft client foundation

Airthz is an original Windows client project for Minecraft Java Edition 1.21.11. It uses a native x64 JVMTI DLL, a Java Attach API injector, and a self-contained Java instrumentation runtime. It is designed to attach to a running Minecraft JVM launched by OneClient.

The current branch contains the first in-game menu implementation path: a Java instrumentation transformer for Minecraft's 1.21.11 keyboard handler, a generated Screen subclass defined in Minecraft's class loader, and a reflective renderer for the Airthz categories and module toggles.

This is still an early client foundation. **The menu code compiles in CI, but must be tested in the actual OneClient/Minecraft runtime before it can be called confirmed working.** Gameplay modules are metadata/toggles only; their individual behavior is not implemented yet.

## Requirements

- Windows 11 x64
- Visual Studio 2022 with **Desktop development with C++**
- CMake 3.24+
- 64-bit JDK 21 (set `JAVA_HOME` to the JDK installation directory)
- Network access to Maven Central for ASM 9.7.1 when building the Java agent

Use a Java runtime compatible with the exact Minecraft 1.21.11 release you launch. The injector and target Minecraft JVM must have compatible architectures.

## Build the native DLL

Open **Developer PowerShell for VS 2022** in this project directory:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
cmake -S . -B build -A x64
cmake --build build --config Release
```

The expected output is `build\Release\Airthz.dll`.

## Build and test the Java agent

The runtime uses ASM to instrument the intermediary Minecraft 1.21.11 keyboard method. Download ASM, compile the runtime and smoke tests, then run the tests:

```powershell
New-Item -ItemType Directory -Force build, runtime\build | Out-Null
Invoke-WebRequest "https://repo.maven.apache.org/maven2/org/ow2/asm/asm/9.7.1/asm-9.7.1.jar" -OutFile build\asm-9.7.1.jar

$asm = "build\asm-9.7.1.jar"
javac -cp $asm -d runtime\build runtime\AirthzRuntime.java runtime\AirthzUiBridge.java runtime\AirthzScreenFactory.java runtime\AirthzModuleRegistry.java runtime\AirthzClientState.java runtime\AirthzSettings.java
javac -cp "runtime\build;$asm" -d runtime\build runtime\AirthzModuleRegistrySmokeTest.java runtime\AirthzUiStateSmokeTest.java
java -cp "runtime\build;$asm" AirthzModuleRegistrySmokeTest
java -cp "runtime\build;$asm" AirthzUiStateSmokeTest
```

Package the runtime and ASM into the self-contained agent JAR expected by the injector:

```powershell
New-Item -ItemType Directory -Force build\agent-jar | Out-Null
Copy-Item runtime\build\* build\agent-jar -Recurse -Force
Push-Location build\agent-jar
jar xf ..\asm-9.7.1.jar
Pop-Location
@"
Manifest-Version: 1.0
Agent-Class: AirthzRuntime
Can-Redefine-Classes: false
Can-Retransform-Classes: true

"@ | Set-Content -Encoding ascii build\agent-jar\MANIFEST.MF
jar --create --file runtime\AirthzRuntime-v3.jar --manifest build\agent-jar\MANIFEST.MF -C build\agent-jar .
```

The GitHub Actions workflow also builds the Windows DLL, compiles the injector, packages the self-contained runtime JAR, and creates a standalone `AirthzInjector.exe` app image with a bundled Java runtime. It publishes an `airthz-windows-x64` artifact on successful runs. The packaged injector includes an `airthz` subfolder containing the expected `build\\Release\\Airthz.dll` and `runtime\\AirthzRuntime-v3.jar` files.

## Build and run the injector

```powershell
New-Item -ItemType Directory -Force build\injector | Out-Null
javac --add-modules jdk.attach -d build\injector injector\AirthzInjector.java
java --add-modules jdk.attach -cp build\injector AirthzInjector
```

Run from the project root so the injector's relative DLL and JAR paths resolve. Select the Minecraft Java process, not the injector process. Only attach to a Minecraft instance you own or are authorized to modify. Do not use this project to bypass another product's authentication.

## Current implementation

- **Native agent:** Windows x64 JVMTI library with attach/load entry points and Minecraft class detection.
- **Injector:** lists JVM processes and loads the native DLL and Java runtime into the selected JVM.
- **Keyboard hook:** ASM transformer targets Minecraft 1.21.11 intermediary `Keyboard.method_1466(JILnet/minecraft/class_11908;)V`; Right Shift (GLFW key 344) opens/closes the menu.
- **Generated screen:** defines an Airthz Screen subclass in Minecraft's own class loader, avoiding a compile-time Fabric mod dependency.
- **Menu:** Crystal, Sword, Mace, Visual, and Utility categories; clicking a module row toggles its registered state.
- **Profiles:** module enabled states, keybinds, and selected category are saved to the user's .airthz/profile.properties file.
- **Module registry:** exposes module lookup, category filtering, enable/disable/toggle operations, and state-change listeners.
- **State/settings foundation:** stores selected category, module keybinds, and typed boolean/number/choice settings.
- **Smoke tests:** verify registry behavior, menu state, keybinds, setting validation, and configuration persistence.

## Known limitations and next work

- The first menu build is a runtime integration prototype. CI runs a mocked Minecraft API test for screen generation, drawing calls, module clicks, and Escape handling. Confirm it against the exact OneClient Minecraft 1.21.11 JVM; if the launcher uses different mappings or class-loader visibility, adjust the transformer accordingly.
- The initial UI has category selection and module toggles. Search, scrolling, per-module setting controls, and persisted profile loading are not wired into the screen yet.
- The listed combat and utility modules are placeholders. Each needs a separate, tested implementation; the registry alone does not implement gameplay behavior.
- Native render hooks, advanced visuals, and module behavior remain future work.
