import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Thread-safe registry for Airthz's client-side modules.
 *
 * This class deliberately contains module state and metadata only. It does
 * not perform gameplay actions or depend on Minecraft classes, so it can be
 * compiled and tested independently before the Minecraft integration layer
 * is added.
 */
public final class AirthzModuleRegistry {
    public enum Category {
        CRYSTAL("Crystal"),
        SWORD("Sword"),
        MACE("Mace"),
        VISUAL("Visual"),
        UTILITY("Utility");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() {
            return displayName;
        }
    }

    @FunctionalInterface
    public interface ModuleListener {
        void onStateChanged(Module module, boolean enabled);
    }

    public static final class Module {
        private final String id;
        private final String name;
        private final String description;
        private final Category category;
        private final AtomicBoolean enabled = new AtomicBoolean(false);

        private Module(String id, String name, String description, Category category) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.category = category;
        }

        public String id() { return id; }
        public String name() { return name; }
        public String description() { return description; }
        public Category category() { return category; }
        public boolean isEnabled() { return enabled.get(); }

        /** Returns true only when the state actually changes. */
        public boolean setEnabled(boolean value) {
            return enabled.getAndSet(value) != value;
        }

        public boolean toggle() {
            return setEnabled(!enabled.get());
        }
    }

    private static final AirthzModuleRegistry INSTANCE = new AirthzModuleRegistry();

    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final CopyOnWriteArrayList<ModuleListener> listeners =
            new CopyOnWriteArrayList<>();

    private AirthzModuleRegistry() {
        registerDefaults();
    }

    public static AirthzModuleRegistry getInstance() {
        return INSTANCE;
    }

    private void registerDefaults() {
        // Crystal
        register("auto-crystal", "Auto Crystal", "Crystal placement and attack module.", Category.CRYSTAL);
        register("auto-hit-crystal", "Auto Hit Crystal", "Crystal hit assistance module.", Category.CRYSTAL);
        register("auto-totem", "Auto Totem", "Totem management module.", Category.CRYSTAL);
        register("anchor-macro", "Anchor Macro", "Respawn-anchor utility module.", Category.CRYSTAL);
        register("safe-anchor", "Safe Anchor", "Safer anchor interaction module.", Category.CRYSTAL);

        // Sword
        register("triggerbot", "Triggerbot", "Target-triggered attack module.", Category.SWORD);
        register("aim-assist", "Aim Assist", "Configurable aim assistance module.", Category.SWORD);
        register("kill-aura", "Kill Aura", "Nearby-target combat module.", Category.SWORD);
        register("silent-aim", "Silent Aim", "Aim calculation module.", Category.SWORD);
        register("auto-shield-breaker", "Auto Shield Breaker", "Shield counterplay module.", Category.SWORD);
        register("w-tap", "W Tap", "Movement timing module.", Category.SWORD);

        // Mace
        register("auto-mace", "Auto Mace", "Mace combat module.", Category.MACE);
        register("auto-pearl-catch", "Auto Pearl Catch", "Ender-pearl response module.", Category.MACE);
        register("breach-swap", "Breach Swap", "Equipment swap helper.", Category.MACE);
        register("shield-drain", "Shield Drain", "Shield pressure module.", Category.MACE);
        register("short-wind-charge", "Short Wind Charge", "Wind-charge timing helper.", Category.MACE);
        register("auto-wind-charge", "Auto Wind Charge", "Wind-charge utility module.", Category.MACE);
        register("wind-charge-aura", "Wind Charge Aura", "Wind-charge combat module.", Category.MACE);
        register("mace-predict", "Mace Predict", "Mace movement prediction module.", Category.MACE);

        // Visual
        register("esp", "ESP", "Entity highlighting module.", Category.VISUAL);
        register("box-esp", "Box ESP", "Entity box rendering module.", Category.VISUAL);
        register("storage-esp", "Storage ESP", "Storage highlighting module.", Category.VISUAL);
        register("spawner-esp", "Spawner ESP", "Spawner highlighting module.", Category.VISUAL);
        register("trajectories", "Trajectories", "Projectile path rendering module.", Category.VISUAL);
        register("target-renderer", "Target Renderer", "Target information rendering module.", Category.VISUAL);
        register("motion-blur", "Motion Blur", "Motion visual effect module.", Category.VISUAL);
        register("hit-effects", "Hit Effects", "Combat visual effects module.", Category.VISUAL);
        register("hud", "HUD", "Heads-up display module.", Category.VISUAL);

        // Utility
        register("anti-web", "Anti Web", "Cobweb movement utility module.", Category.UTILITY);
        register("auto-tool", "Auto Tool", "Tool selection utility module.", Category.UTILITY);
        register("auto-elytra", "Auto Elytra", "Elytra equipment utility module.", Category.UTILITY);
        register("crit-helper", "Crit Helper", "Critical-hit timing helper.", Category.UTILITY);
        register("click-friend", "Click Friend", "Friend-list interaction utility.", Category.UTILITY);
    }

    public synchronized Module register(String id, String name, String description, Category category) {
        String key = normalizeId(id);
        if (modules.containsKey(key)) {
            throw new IllegalArgumentException("Module already registered: " + key);
        }
        Module module = new Module(
                key,
                requireText(name, "name"),
                Objects.requireNonNull(description, "description"),
                Objects.requireNonNull(category, "category")
        );
        modules.put(key, module);
        return module;
    }

    public Module get(String id) {
        synchronized (this) {
            return modules.get(normalizeId(id));
        }
    }

    public List<Module> getAll() {
        synchronized (this) {
            return Collections.unmodifiableList(new ArrayList<>(modules.values()));
        }
    }

    public List<Module> getByCategory(Category category) {
        Objects.requireNonNull(category, "category");
        List<Module> result = new ArrayList<>();
        synchronized (this) {
            for (Module module : modules.values()) {
                if (module.category() == category) result.add(module);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public Collection<Category> getCategories() {
        return List.of(Category.values());
    }

    public boolean setEnabled(String id, boolean enabled) {
        Module module = requireModule(id);
        boolean changed = module.setEnabled(enabled);
        if (changed) notifyListeners(module, enabled);
        return changed;
    }

    public boolean toggle(String id) {
        Module module = requireModule(id);
        boolean enabled = !module.isEnabled();
        boolean changed = module.setEnabled(enabled);
        if (changed) notifyListeners(module, enabled);
        return changed;
    }

    public void addListener(ModuleListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void removeListener(ModuleListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(Module module, boolean enabled) {
        for (ModuleListener listener : listeners) {
            try {
                listener.onStateChanged(module, enabled);
            } catch (RuntimeException error) {
                System.err.println("[Airthz] Module listener failed: " + error.getMessage());
            }
        }
    }

    private Module requireModule(String id) {
        Module module = get(id);
        if (module == null) {
            throw new IllegalArgumentException("Unknown Airthz module: " + id);
        }
        return module;
    }

    private static String normalizeId(String id) {
        return requireText(id, "id").toLowerCase(Locale.ROOT);
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) throw new IllegalArgumentException(field + " cannot be blank");
        return value.trim();
    }
}
