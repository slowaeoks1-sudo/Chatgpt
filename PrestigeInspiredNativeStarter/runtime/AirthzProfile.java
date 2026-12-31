import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

/** Persists module states, keybinds, and the selected menu category. */
public final class AirthzProfile {
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);
    private static final Path PROFILE_PATH = Path.of(
            System.getProperty("user.home"), ".airthz", "profile.properties");

    private AirthzProfile() {}

    public static void initialize() {
        if (!INITIALIZED.compareAndSet(false, true)) return;
        try {
            load(PROFILE_PATH);
            AirthzModuleRegistry.getInstance().addListener((module, enabled) -> saveQuietly());
            AirthzBootstrap.log("Profile loaded from " + PROFILE_PATH);
        } catch (Throwable error) {
            AirthzBootstrap.log("Profile initialization failed: " + error);
        }
    }

    public static synchronized void save(Path path) throws IOException {
        Properties properties = new Properties();
        AirthzModuleRegistry registry = AirthzModuleRegistry.getInstance();
        for (AirthzModuleRegistry.Module module : registry.getAll()) {
            properties.setProperty("module." + module.id() + ".enabled",
                    Boolean.toString(module.isEnabled()));
        }
        for (var entry : AirthzClientState.getInstance().getModuleKeybinds().entrySet()) {
            properties.setProperty("bind." + entry.getKey(), Integer.toString(entry.getValue()));
        }
        properties.setProperty("ui.category",
                AirthzClientState.getInstance().getSelectedCategory().name());

        Path absolute = path.toAbsolutePath();
        Path parent = absolute.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path temporary = absolute.resolveSibling(absolute.getFileName() + ".tmp");
        try (OutputStream output = Files.newOutputStream(temporary)) {
            properties.store(output, "Airthz profile");
        }
        try {
            Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException unsupported) {
            Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static synchronized void load(Path path) throws IOException {
        if (!Files.isRegularFile(path)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        }

        AirthzModuleRegistry registry = AirthzModuleRegistry.getInstance();
        for (AirthzModuleRegistry.Module module : registry.getAll()) {
            String raw = properties.getProperty("module." + module.id() + ".enabled");
            if (raw != null) {
                registry.setEnabled(module.id(), Boolean.parseBoolean(raw));
            }
        }

        AirthzClientState state = AirthzClientState.getInstance();
        for (String key : properties.stringPropertyNames()) {
            if (!key.startsWith("bind.")) continue;
            String id = key.substring("bind.".length());
            try {
                state.setModuleKeybind(id, Integer.parseInt(properties.getProperty(key)));
            } catch (RuntimeException invalid) {
                AirthzBootstrap.log("Ignoring invalid keybind " + key);
            }
        }

        String category = properties.getProperty("ui.category");
        if (category != null) {
            try {
                state.setSelectedCategory(AirthzModuleRegistry.Category.valueOf(category));
            } catch (IllegalArgumentException invalid) {
                AirthzBootstrap.log("Ignoring invalid saved category: " + category);
            }
        }
    }

    public static void saveQuietly() {
        try {
            save(PROFILE_PATH);
        } catch (IOException error) {
            AirthzBootstrap.log("Could not save profile: " + error);
        }
    }
}
