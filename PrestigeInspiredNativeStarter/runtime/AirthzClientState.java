import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * UI-facing state shared by the Airthz menu and its input/render bridge.
 * GLFW key codes are stored as integers; RIGHT_SHIFT is 344.
 */
public final class AirthzClientState {
    public static final int KEY_UNKNOWN = -1;
    public static final int KEY_RIGHT_SHIFT = 344;

    private static final AirthzClientState INSTANCE = new AirthzClientState();

    private final AtomicBoolean menuOpen = new AtomicBoolean(false);
    private final AtomicInteger selectedCategory =
            new AtomicInteger(AirthzModuleRegistry.Category.CRYSTAL.ordinal());
    private final Map<String, Integer> moduleKeybinds = new ConcurrentHashMap<>();

    private AirthzClientState() {}

    public static AirthzClientState getInstance() {
        return INSTANCE;
    }

    public boolean isMenuOpen() {
        return menuOpen.get();
    }

    public boolean setMenuOpen(boolean open) {
        return menuOpen.getAndSet(open) != open;
    }

    public boolean toggleMenu() {
        return setMenuOpen(!menuOpen.get());
    }

    public AirthzModuleRegistry.Category getSelectedCategory() {
        int index = selectedCategory.get();
        AirthzModuleRegistry.Category[] values =
                AirthzModuleRegistry.Category.values();
        if (index < 0 || index >= values.length) {
            return AirthzModuleRegistry.Category.CRYSTAL;
        }
        return values[index];
    }

    public void setSelectedCategory(AirthzModuleRegistry.Category category) {
        Objects.requireNonNull(category, "category");
        selectedCategory.set(category.ordinal());
    }

    public int getModuleKeybind(String moduleId) {
        return moduleKeybinds.getOrDefault(normalize(moduleId), KEY_UNKNOWN);
    }

    public void setModuleKeybind(String moduleId, int keyCode) {
        if (keyCode < KEY_UNKNOWN) {
            throw new IllegalArgumentException("Invalid key code: " + keyCode);
        }
        String id = normalize(moduleId);
        if (keyCode == KEY_UNKNOWN) {
            moduleKeybinds.remove(id);
        } else {
            moduleKeybinds.put(id, keyCode);
        }
    }

    public Map<String, Integer> getModuleKeybinds() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(moduleKeybinds));
    }

    public void clearModuleKeybinds() {
        moduleKeybinds.clear();
    }

    private static String normalize(String id) {
        Objects.requireNonNull(id, "moduleId");
        String normalized = id.trim().toLowerCase(java.util.Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("moduleId cannot be blank");
        }
        return normalized;
    }
}
