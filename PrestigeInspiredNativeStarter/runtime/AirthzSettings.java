import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Typed, validated settings with simple Properties-based persistence. */
public final class AirthzSettings {
    public abstract static class Setting<T> {
        private final String id;
        private final String label;
        private final T defaultValue;
        private volatile T value;
        private final CopyOnWriteArrayList<Consumer<T>> listeners =
                new CopyOnWriteArrayList<>();

        protected Setting(String id, String label, T defaultValue) {
            this.id = requireText(id, "id");
            this.label = requireText(label, "label");
            this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
            this.value = defaultValue;
        }

        public final String id() { return id; }
        public final String label() { return label; }
        public final T defaultValue() { return defaultValue; }
        public final T get() { return value; }

        public final void set(T next) {
            T validated = validate(Objects.requireNonNull(next, "value"));
            T previous = value;
            if (Objects.equals(previous, validated)) return;
            value = validated;
            for (Consumer<T> listener : listeners) {
                try {
                    listener.accept(validated);
                } catch (RuntimeException error) {
                    System.err.println("[Airthz] Setting listener failed: " + error.getMessage());
                }
            }
        }

        public final void addListener(Consumer<T> listener) {
            listeners.add(Objects.requireNonNull(listener, "listener"));
        }

        protected abstract T validate(T value);
        protected abstract String encode();
        protected abstract void decode(String value);

        private void load(String raw) {
            try {
                decode(raw);
            } catch (RuntimeException error) {
                System.err.println("[Airthz] Ignoring invalid setting " + id + ": " + error.getMessage());
                set(defaultValue);
            }
        }
    }

    public static final class BooleanSetting extends Setting<Boolean> {
        public BooleanSetting(String id, String label, boolean defaultValue) {
            super(id, label, defaultValue);
        }
        @Override protected Boolean validate(Boolean value) { return value; }
        @Override protected String encode() { return Boolean.toString(get()); }
        @Override protected void decode(String raw) {
            if (!"true".equalsIgnoreCase(raw) && !"false".equalsIgnoreCase(raw)) {
                throw new IllegalArgumentException("expected true or false");
            }
            set(Boolean.parseBoolean(raw));
        }
    }

    public static final class NumberSetting extends Setting<Double> {
        private final double minimum;
        private final double maximum;
        private final double step;

        public NumberSetting(String id, String label, double defaultValue,
                             double minimum, double maximum, double step) {
            super(id, label, defaultValue);
            if (!Double.isFinite(minimum) || !Double.isFinite(maximum)
                    || minimum > maximum || step <= 0 || !Double.isFinite(step)) {
                throw new IllegalArgumentException("Invalid number setting range");
            }
            this.minimum = minimum;
            this.maximum = maximum;
            this.step = step;
            set(defaultValue);
        }

        public double minimum() { return minimum; }
        public double maximum() { return maximum; }
        public double step() { return step; }

        @Override protected Double validate(Double value) {
            if (!Double.isFinite(value) || value < minimum || value > maximum) {
                throw new IllegalArgumentException("value must be between " + minimum + " and " + maximum);
            }
            return value;
        }
        @Override protected String encode() { return Double.toString(get()); }
        @Override protected void decode(String raw) { set(Double.parseDouble(raw)); }
    }

    public static final class ChoiceSetting extends Setting<String> {
        private final List<String> choices;

        public ChoiceSetting(String id, String label, String defaultValue, List<String> choices) {
            super(id, label, defaultValue);
            if (choices == null || choices.isEmpty()) {
                throw new IllegalArgumentException("choices cannot be empty");
            }
            List<String> copy = new ArrayList<>();
            for (String choice : choices) copy.add(requireText(choice, "choice"));
            this.choices = Collections.unmodifiableList(copy);
            set(defaultValue);
        }

        public List<String> choices() { return choices; }

        @Override protected String validate(String value) {
            if (!choices.contains(value)) {
                throw new IllegalArgumentException("unknown choice: " + value);
            }
            return value;
        }
        @Override protected String encode() { return get(); }
        @Override protected void decode(String raw) { set(raw); }
    }

    private final Map<String, Setting<?>> settings = new LinkedHashMap<>();

    public synchronized <T extends Setting<?>> T register(T setting) {
        Objects.requireNonNull(setting, "setting");
        if (settings.putIfAbsent(setting.id(), setting) != null) {
            throw new IllegalArgumentException("Setting already registered: " + setting.id());
        }
        return setting;
    }

    public synchronized Setting<?> get(String id) {
        return settings.get(requireText(id, "id"));
    }

    public synchronized List<Setting<?>> all() {
        return Collections.unmodifiableList(new ArrayList<>(settings.values()));
    }

    public void save(Path file) throws IOException {
        Properties properties = new Properties();
        synchronized (this) {
            for (Setting<?> setting : settings.values()) {
                properties.setProperty(setting.id(), setting.encode());
            }
        }

        Path absolute = file.toAbsolutePath();
        Path parent = absolute.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path temporary = absolute.resolveSibling(absolute.getFileName() + ".tmp");
        try (OutputStream output = Files.newOutputStream(temporary)) {
            properties.store(output, "Airthz settings");
        }
        try {
            Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicMoveUnavailable) {
            Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public void load(Path file) throws IOException {
        if (!Files.isRegularFile(file)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
        }
        synchronized (this) {
            for (Setting<?> setting : settings.values()) {
                String raw = properties.getProperty(setting.id());
                if (raw != null) setting.load(raw);
            }
        }
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        String trimmed = value.trim();
        if (trimmed.isEmpty()) throw new IllegalArgumentException(field + " cannot be blank");
        return trimmed;
    }
}
