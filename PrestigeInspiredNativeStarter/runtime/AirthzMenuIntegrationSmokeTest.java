import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_309;
import net.minecraft.class_310;
import net.minecraft.class_332;

public final class AirthzMenuIntegrationSmokeTest {
    public static void main(String[] args) throws Exception {
        class_310 client = new class_310();
        class_309 keyboard = new class_309(client);
        AirthzClientState state = AirthzClientState.getInstance();
        state.setMenuOpen(false);

        AirthzCore.onMinecraftKey(keyboard, 1, new class_11908(344));
        check(state.isMenuOpen(), "menu state opens");
        check(client.field_1755 != null, "generated screen is installed");
        check(client.field_1755.getClass().getName().equals("net.minecraft.class_437$AirthzScreen"),
                "generated screen uses Minecraft package");

        client.field_1755.getClass()
                .getMethod("method_25394", class_332.class, int.class, int.class, float.class)
                .invoke(client.field_1755, new class_332(), 0, 0, 0.0f);

        client.field_1755.getClass()
                .getMethod("method_25402", class_11909.class, boolean.class)
                .invoke(client.field_1755, new class_11909(320, 175, 0), false);
        check(AirthzModuleRegistry.getInstance().get("auto-crystal").isEnabled(),
                "click toggles visible module");

        client.field_1755.getClass()
                .getMethod("method_25404", class_11908.class)
                .invoke(client.field_1755, new class_11908(256));
        check(client.field_1755 == null, "Escape closes generated screen");
        check(!state.isMenuOpen(), "menu state closes");

        System.out.println("[Airthz] Generated Minecraft menu integration smoke test passed.");
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError("Failed: " + label);
    }
}
