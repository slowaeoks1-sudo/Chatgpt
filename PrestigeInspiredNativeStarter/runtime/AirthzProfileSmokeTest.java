import java.nio.file.Files;
import java.nio.file.Path;

public final class AirthzProfileSmokeTest {
    public static void main(String[] args) throws Exception {
        AirthzModuleRegistry registry = AirthzModuleRegistry.getInstance();
        AirthzClientState state = AirthzClientState.getInstance();
        Path file = Files.createTempFile("airthz-profile", ".properties");
        try {
            registry.setEnabled("esp", true);
            state.setModuleKeybind("esp", 35);
            state.setSelectedCategory(AirthzModuleRegistry.Category.VISUAL);
            AirthzProfile.save(file);

            registry.setEnabled("esp", false);
            state.setModuleKeybind("esp", AirthzClientState.KEY_UNKNOWN);
            state.setSelectedCategory(AirthzModuleRegistry.Category.CRYSTAL);

            AirthzProfile.load(file);
            check(registry.get("esp").isEnabled(), "module state restored");
            check(state.getModuleKeybind("esp") == 35, "module keybind restored");
            check(state.getSelectedCategory() == AirthzModuleRegistry.Category.VISUAL,
                    "selected category restored");
        } finally {
            Files.deleteIfExists(file);
        }
        System.out.println("[Airthz] Profile persistence smoke test passed.");
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError("Failed: " + label);
    }
}
