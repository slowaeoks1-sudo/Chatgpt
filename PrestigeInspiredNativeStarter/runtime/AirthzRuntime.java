
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Constructor;

public class AirthzRuntime {

    public static void agentmain(
        String arguments,
        Instrumentation instrumentation
    ) {
        log("Screen inspection started.");

        try {
            ClassLoader loader = null;

            for (Class<?> type : instrumentation.getAllLoadedClasses()) {
                if (type.getName().equals("net.minecraft.class_310")) {
                    loader = type.getClassLoader();
                    break;
                }
            }

            if (loader == null) {
                log("Minecraft loader not found.");
                return;
            }

            Class<?> screen = Class.forName(
                "net.minecraft.class_437",
                false,
                loader
            );

            log("Screen class found: " + screen.getName());

            for (Constructor<?> constructor :
                    screen.getDeclaredConstructors()) {
                log("Constructor: " + constructor);
            }

            log("Screen inspection completed.");

        } catch (Throwable error) {
            log("Screen inspection failed: " + error);
        }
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
        } catch (Exception ignored) {}
    }
}
