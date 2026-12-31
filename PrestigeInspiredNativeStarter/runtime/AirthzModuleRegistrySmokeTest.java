/**
 * Dependency-free smoke test for AirthzModuleRegistry.
 * Run with: java -cp runtime/build AirthzModuleRegistrySmokeTest
 */
public final class AirthzModuleRegistrySmokeTest {
    public static void main(String[] args) {
        AirthzModuleRegistry registry = AirthzModuleRegistry.getInstance();

        check(registry.getByCategory(AirthzModuleRegistry.Category.CRYSTAL).size() == 5,
                "Crystal module count");
        check(registry.getByCategory(AirthzModuleRegistry.Category.SWORD).size() == 6,
                "Sword module count");
        check(registry.getByCategory(AirthzModuleRegistry.Category.MACE).size() == 8,
                "Mace module count");
        check(registry.get("AUTO-CRYSTAL") != null, "case-insensitive module lookup");

        final int[] notifications = {0};
        final boolean[] lastState = {false};
        AirthzModuleRegistry.ModuleListener listener = (module, enabled) -> {
            notifications[0]++;
            lastState[0] = enabled;
        };

        registry.addListener(listener);
        check(registry.setEnabled("auto-crystal", true), "first enable changes state");
        check(!registry.setEnabled("auto-crystal", true), "repeated enable is a no-op");
        check(registry.toggle("auto-crystal"), "toggle changes state");
        registry.removeListener(listener);

        check(notifications[0] == 2, "listener called only for state changes");
        check(!lastState[0], "listener receives final disabled state");
        check(!registry.get("auto-crystal").isEnabled(), "module ends disabled");

        boolean unknownRejected = false;
        try {
            registry.setEnabled("not-a-real-module", true);
        } catch (IllegalArgumentException expected) {
            unknownRejected = true;
        }
        check(unknownRejected, "unknown module IDs are rejected");

        System.out.println("[Airthz] Module registry smoke test passed.");
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError("Failed: " + label);
        }
    }
}
