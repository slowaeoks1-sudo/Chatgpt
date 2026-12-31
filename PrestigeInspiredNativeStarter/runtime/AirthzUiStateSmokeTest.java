import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class AirthzUiStateSmokeTest {
    public static void main(String[] args) throws Exception {
        AirthzClientState state = AirthzClientState.getInstance();
        state.setMenuOpen(false);
        check(state.toggleMenu() && state.isMenuOpen(), "menu toggles open");
        check(state.toggleMenu() && !state.isMenuOpen(), "menu toggles closed");
        check(state.getSelectedCategory() == AirthzModuleRegistry.Category.CRYSTAL,
                "default selected category");
        state.setSelectedCategory(AirthzModuleRegistry.Category.VISUAL);
        check(state.getSelectedCategory() == AirthzModuleRegistry.Category.VISUAL,
                "selected category updates");
        state.setModuleKeybind("ESP", 35);
        check(state.getModuleKeybind("esp") == 35, "module keybind is case-insensitive");
        state.setModuleKeybind("esp", AirthzClientState.KEY_UNKNOWN);
        check(state.getModuleKeybind("esp") == AirthzClientState.KEY_UNKNOWN,
                "unknown key removes binding");

        AirthzSettings settings = new AirthzSettings();
        AirthzSettings.BooleanSetting enabled =
                settings.register(new AirthzSettings.BooleanSetting(
                        "esp.enabled", "Enabled", false));
        AirthzSettings.NumberSetting range =
                settings.register(new AirthzSettings.NumberSetting(
                        "esp.range", "Range", 32.0, 1.0, 128.0, 1.0));
        AirthzSettings.ChoiceSetting mode =
                settings.register(new AirthzSettings.ChoiceSetting(
                        "esp.mode", "Mode", "Outline", List.of("Outline", "Box", "Glow")));

        enabled.set(true);
        range.set(48.0);
        mode.set("Glow");

        Path file = Files.createTempFile("airthz-settings", ".properties");
        try {
            settings.save(file);
            enabled.set(false);
            range.set(12.0);
            mode.set("Box");
            settings.load(file);
            check(enabled.get(), "boolean setting restores");
            check(range.get() == 48.0, "number setting restores");
            check(mode.get().equals("Glow"), "choice setting restores");
        } finally {
            Files.deleteIfExists(file);
        }

        boolean invalidRangeRejected = false;
        try {
            range.set(999.0);
        } catch (IllegalArgumentException expected) {
            invalidRangeRejected = true;
        }
        check(invalidRangeRejected, "number range validation");

        System.out.println("[Airthz] UI state and settings smoke test passed.");
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError("Failed: " + label);
    }
}
