# Prestige-inspired native Minecraft client — starter

This is a **native x64 JVMTI agent skeleton**, not a finished Minecraft client and not a post-launch process injector. It establishes the native/JVM boundary without using remote-process injection techniques.

## Why this loading model

Minecraft Java Edition runs inside a JVM. A native DLL loaded into `javaw.exe` does not automatically gain safe access to Minecraft's Java classes. The supported JVM agent entry point (`Agent_OnLoad`) provides a JVMTI environment and a place to coordinate with the JVM. This starter is loaded at JVM startup using `-agentpath`.

A normal Minecraft launcher may not expose custom JVM arguments in a convenient way. For the first test, use a local test Java program or a launcher profile that permits adding JVM arguments. Do not attach this to a third-party process or bypass another product's authentication.

## Requirements

- Windows 11 x64
- Visual Studio 2022 with **Desktop development with C++**
- CMake 3.24+
- 64-bit JDK 21 (set `JAVA_HOME` to its installation directory)

Minecraft 1.21.11's exact runtime Java requirement should be checked against the official game release metadata before integration. The native agent must match the JVM architecture and supported JVMTI version.

## Build

Open a **Developer PowerShell for VS 2022**:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
cmake -S . -B build -A x64
cmake --build build --config Release
```

The DLL will be under `build\Release\prestige_inspired_agent.dll` (or the generator's equivalent output directory).

## Safe smoke test

Create a tiny Java test class, then run it with the agent:

```powershell
java -agentpath:"C:\full\path\to\prestige_inspired_agent.dll" -version
```

The agent writes diagnostic messages to the Windows debugger output. Use DebugView or Visual Studio's Output window to observe them.

## Next milestones

1. Verify the agent loads in the correct 64-bit JVM.
2. Add class-load notifications and identify when Minecraft's client classes become available.
3. Build a Java/JNI bridge for a small, non-invasive in-game overlay.
4. Add GUI settings, keybinds, and client modules.

## Important limitation

This starter does **not** implement a DLL injector, authentication removal for Prestige, Minecraft gameplay modifications, or a client payload. Those require separate implementation and compatibility testing. It is an initial native integration scaffold only.
