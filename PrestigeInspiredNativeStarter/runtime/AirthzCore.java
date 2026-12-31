import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Minecraft-facing state and callbacks. This class is appended to the
 * bootstrap search path so Minecraft's KnotClassLoader can always resolve it.
 * Keep this class free of java.instrument types.
 */
public final class AirthzCore {
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);

    private AirthzCore() {}

    public static void initialize() {
        if (!INITIALIZED.compareAndSet(false, true)) return;
        try {
            AirthzProfile.initialize();
            AirthzModuleRegistry registry = AirthzModuleRegistry.getInstance();
            log("Bootstrap core ready: " + registry.getAll().size() + " modules.");
        } catch (Throwable error) {
            log("Core initialization failed: " + error);
        }
    }

    /** Called by bytecode injected into Minecraft Keyboard.onKey. */
    public static void onMinecraftKey(Object keyboard, int action, Object keyInput) {
        try {
            int keyCode = ((Number) keyInput.getClass().getMethod("key").invoke(keyInput)).intValue();
            if (action != 1) return;
            if (keyCode == AirthzClientState.KEY_RIGHT_SHIFT) {
                AirthzUiBridge.toggleFromKeyboard(keyboard);
                return;
            }
            AirthzModuleRegistry registry = AirthzModuleRegistry.getInstance();
            for (AirthzModuleRegistry.Module module : registry.getAll()) {
                int bind = AirthzClientState.getInstance().getModuleKeybind(module.id());
                if (bind == keyCode && bind != AirthzClientState.KEY_UNKNOWN) {
                    registry.toggle(module.id());
                }
            }
        } catch (Throwable error) {
            log("Keyboard callback failed: " + error);
        }
    }

    public static void log(String message) {
        try {
            java.nio.file.Files.writeString(
                    java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "AirthzRuntime.log"),
                    "[Airthz] " + message + System.lineSeparator(),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception ignored) {}
    }
}
