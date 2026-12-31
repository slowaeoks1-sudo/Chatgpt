import java.lang.instrument.Instrumentation;

public class AirthzRuntime {

    public static void agentmain(
        String arguments,
        Instrumentation instrumentation
    ) {
        log("Airthz Java runtime loaded.");

        try {
            AirthzModuleRegistry registry = AirthzModuleRegistry.getInstance();
            log("Module registry ready: " + registry.getAll().size() + " modules.");

            for (AirthzModuleRegistry.Category category : registry.getCategories()) {
                log(category.displayName() + ": "
                        + registry.getByCategory(category).size() + " modules");
            }

            ClassLoader minecraftLoader = findMinecraftClassLoader(instrumentation);
            if (minecraftLoader == null) {
                log("Minecraft class loader not found; registry initialized, UI integration pending.");
                return;
            }

            Class<?> screen = Class.forName(
                    "net.minecraft.class_437",
                    false,
                    minecraftLoader
            );
            log("Minecraft Screen class found: " + screen.getName());
            log("Screen inspection complete; no screen has been opened yet.");

        } catch (Throwable error) {
            log("Runtime initialization failed: " + error);
        }
    }

    private static ClassLoader findMinecraftClassLoader(Instrumentation instrumentation) {
        for (Class<?> type : instrumentation.getAllLoadedClasses()) {
            if (type.getName().equals("net.minecraft.class_310")) {
                return type.getClassLoader();
            }
        }
        return null;
    }

    private static void log(String message) {
        try {
            java.nio.file.Files.writeString(
                    java.nio.file.Path.of(
                            System.getProperty("java.io.tmpdir"),
                            "AirthzRuntime.log"
                    ),
                    "[Airthz] " + message + System.lineSeparator(),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND
            );
        } catch (Exception ignored) {
            // Logging must never prevent the agent from initializing.
        }
    }
}
