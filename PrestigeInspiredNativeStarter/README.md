# Airthz — native Minecraft client foundation

Airthz is an original Windows client project for Minecraft Java Edition 1.21.11. The current starter combines a native x64 JVMTI DLL, a Java Attach API injector, a Java agent runtime, and a Minecraft-independent module registry.

This is an early foundation, **not a finished client**. The module registry stores module metadata and enabled state; it does not yet implement gameplay actions, rendering, or the in-game GUI.

## Requirements

- Windows 11 x64
- Visual Studio 2022 with **Desktop development with C++**
- CMake 3.24+
- 64-bit JDK 21 (set `JAVA_HOME` to the JDK installation directory)

Use a Java runtime compatible with the exact Minecraft 1.21.11 release you launch. The injector and target Minecraft JVM must have compatible architectures.

## Build the native DLL

Open **Developer PowerShell for VS 2022** in this project directory:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
cmake -S . -B build -A x64
cmake --build build --config Release
```

The expected output is `build\Release\Airthz.dll`.

## Build and test the Java runtime

The injector expects `runtime\AirthzRuntime-v3.jar`. Compile the runtime and module registry, then run the dependency-free registry smoke test:

```powershell
New-Item -ItemType Directory -Force runtime\build | Out-Null
javac -d runtime\build runtime\AirthzRuntime.java runtime\AirthzModuleRegistry.java
javac -cp runtime\build -d runtime\build runtime\AirthzModuleRegistrySmokeTest.java
java -cp runtime\build AirthzModuleRegistrySmokeTest
```

After the test passes, package the Java agent:

```powershell
@"
Manifest-Version: 1.0
Agent-Class: AirthzRuntime
Can-Redefine-Classes: false
Can-Retransform-Classes: false

"@ | Set-Content -Encoding ascii runtime\MANIFEST.MF
jar --create --file runtime\AirthzRuntime-v3.jar --manifest runtime\MANIFEST.MF -C runtime\build .
```

## Build the injector

Compile with the JDK's Attach API module:

```powershell
New-Item -ItemType Directory -Force build\injector | Out-Null
javac --add-modules jdk.attach -d build\injector injector\AirthzInjector.java
```

Run it from the project root so its relative DLL and JAR paths resolve:

```powershell
java --add-modules jdk.attach -cp build\injector AirthzInjector
```

Select the Minecraft Java process, not the injector process. Only attach to a Minecraft instance you own or are authorized to modify. Do not use this project to bypass another product's authentication.

## Current implementation

- **Native agent:** Windows x64 JVMTI library with attach/load entry points and Minecraft class detection.
- **Java runtime:** initializes the module registry, then discovers the Minecraft class loader and Screen class.
- **Injector:** lists JVM processes and loads the native DLL and Java runtime into the selected JVM.
- **Module registry:** defines the initial Crystal, Sword, Mace, Visual, and Utility categories; exposes module lookup, category filtering, enable/disable/toggle operations, and state-change listeners.
- **Menu state:** tracks menu visibility, selected category, and per-module GLFW keybinds (Right Shift is key code 344).
- **Settings:** provides validated boolean, numeric, and choice settings with Properties-based save/load.
- **Smoke tests:** verify registry behavior, menu state, keybinds, setting validation, and configuration persistence.

The registry is deliberately independent of Minecraft classes so it can be tested and extended before UI integration. Module names are placeholders for Airthz's own implementations; no Prestige source or payload is included.

## Next engineering milestones

1. Implement a compatible Minecraft 1.21.11 input/render integration.
2. Connect the menu state and settings model to a Right Shift menu.
3. Add settings controls and persist user configuration.
4. Add and test modules individually, beginning with harmless visual features.

## Important limitations

The current runtime only discovers Minecraft classes; it does not yet create or display a Screen. The native agent and injector provide the loading foundation, not a working in-game interface. Rendering, key handling, settings persistence, and module behavior still need implementation and compatibility testing.
