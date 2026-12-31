import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.jar.JarFile;

/**
 * System-loader agent entry point. It appends its self-contained JAR to the
 * bootstrap search path, then delegates the actual runtime to bootstrap so
 * Minecraft's KnotClassLoader can resolve the injected callback safely.
 */
public final class AirthzRuntime {
    private static JarFile bootstrapJar;

    private AirthzRuntime() {}

    public static synchronized void agentmain(String arguments, Instrumentation instrumentation) {
        try {
            Path jarPath = Path.of(AirthzRuntime.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            bootstrapJar = new JarFile(jarPath.toFile());
            instrumentation.appendToBootstrapClassLoaderSearch(bootstrapJar);

            Class<?> bootstrap = Class.forName("AirthzBootstrap", true, null);
            Method initialize = bootstrap.getMethod("initialize", Instrumentation.class);
            initialize.invoke(null, instrumentation);
        } catch (Throwable error) {
            log("Agent bootstrap failed: " + error);
            error.printStackTrace();
        }
    }

    private static void log(String message) {
        try {
            java.nio.file.Files.writeString(
                    Path.of(System.getProperty("java.io.tmpdir"), "AirthzRuntime.log"),
                    "[Airthz] " + message + System.lineSeparator(),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception ignored) {}
    }
}
