import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.invoke.MethodHandles;
import java.util.List;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Reflection-only Minecraft bridge; keeps the rest of Airthz free of MC compile dependencies. */
public final class AirthzUiBridge {
    private static final String MINECRAFT_CLIENT = "net.minecraft.class_310";
    private static final String SCREEN = "net.minecraft.class_437";
    private static final String TEXT = "net.minecraft.class_2561";
    private static final String DRAW_CONTEXT = "net.minecraft.class_332";
    private static volatile Object minecraftClient;
    private static volatile Class<?> generatedScreenClass;

    private AirthzUiBridge() {}

    public static void toggleFromKeyboard(Object keyboard) {
        try {
            Object client = findClient(keyboard);
            if (client == null) {
                AirthzCore.log("Could not locate MinecraftClient from Keyboard.");
                return;
            }
            minecraftClient = client;
            ClassLoader loader = client.getClass().getClassLoader();
            Class<?> screenType = Class.forName(SCREEN, false, loader);
            Object current = readScreen(client, screenType);

            if (current != null && isAirthzScreen(current)) {
                setScreen(client, screenType, null);
                AirthzClientState.getInstance().setMenuOpen(false);
                AirthzCore.log("Airthz menu closed.");
            } else {
                Object menu = AirthzScreenFactory.create(loader, screenType);
                setScreen(client, screenType, menu);
                AirthzClientState.getInstance().setMenuOpen(true);
                AirthzCore.log("Airthz menu opened.");
            }
        } catch (Throwable error) {
            AirthzCore.log("Unable to toggle Airthz menu: " + error);
            error.printStackTrace();
        }
    }

    public static void render(Object screen, Object context, int mouseX, int mouseY, float delta) {
        try {
            ClassLoader loader = screen.getClass().getClassLoader();
            Class<?> drawType = Class.forName(DRAW_CONTEXT, false, loader);
            Class<?> screenType = Class.forName(SCREEN, false, loader);
            int screenWidth = readInt(screenType, screen, "field_22789");
            int screenHeight = readInt(screenType, screen, "field_22790");
            Object textRenderer = readObject(screenType, screen, "field_22793");

            Method fill = drawType.getMethod("method_25294",
                    int.class, int.class, int.class, int.class, int.class);
            Method drawText = drawType.getMethod("method_25303",
                    textRenderer.getClass(), String.class, int.class, int.class, int.class);

            int panelWidth = Math.min(540, Math.max(320, screenWidth - 24));
            int panelHeight = Math.min(420, Math.max(250, screenHeight - 24));
            int left = (screenWidth - panelWidth) / 2;
            int top = (screenHeight - panelHeight) / 2;
            int sidebarWidth = 148;
            int contentLeft = left + sidebarWidth;

            fill.invoke(context, left, top, left + panelWidth, top + panelHeight, 0xF20D111B);
            fill.invoke(context, left, top, left + panelWidth, top + 38, 0xFF171E2C);
            fill.invoke(context, left, top + 38, left + sidebarWidth, top + panelHeight, 0xFF111722);
            fill.invoke(context, contentLeft, top + 38, contentLeft + 1, top + panelHeight, 0xFF273246);
            drawText.invoke(context, textRenderer, "AIRHTZ", left + 16, top + 13, 0xFF8CB8FF);
            drawText.invoke(context, textRenderer, "MINECRAFT 1.21.11  /  RIGHT SHIFT TO CLOSE",
                    left + 104, top + 15, 0xFF9BA8BC);

            AirthzModuleRegistry registry = AirthzModuleRegistry.getInstance();
            AirthzClientState state = AirthzClientState.getInstance();
            AirthzModuleRegistry.Category selected = state.getSelectedCategory();
            AirthzModuleRegistry.Category[] categories = AirthzModuleRegistry.Category.values();

            drawText.invoke(context, textRenderer, "CATEGORIES", left + 14, top + 52, 0xFF73839B);
            for (int i = 0; i < categories.length; i++) {
                int rowTop = top + 68 + i * 34;
                boolean active = categories[i] == selected;
                if (active) {
                    fill.invoke(context, left + 8, rowTop - 5, left + sidebarWidth - 8,
                            rowTop + 22, 0xFF253B59);
                    fill.invoke(context, left + 8, rowTop - 5, left + 11,
                            rowTop + 22, 0xFF78AFFF);
                }
                drawText.invoke(context, textRenderer, categories[i].displayName(),
                        left + 20, rowTop + 3, active ? 0xFFFFFFFF : 0xFFAFB9C9);
            }

            drawText.invoke(context, textRenderer, selected.displayName().toUpperCase(),
                    contentLeft + 18, top + 54, 0xFFE8EEF8);
            List<AirthzModuleRegistry.Module> modules = registry.getByCategory(selected);
            int rowStart = top + 76;
            int rowHeight = 32;
            int maxRows = Math.max(1, (panelHeight - 94) / rowHeight);
            for (int i = 0; i < modules.size() && i < maxRows; i++) {
                AirthzModuleRegistry.Module module = modules.get(i);
                int rowTop = rowStart + i * rowHeight;
                boolean enabled = module.isEnabled();
                fill.invoke(context, contentLeft + 12, rowTop,
                        left + panelWidth - 14, rowTop + 27,
                        enabled ? 0xFF1D2D3D : 0xFF171F2B);
                drawText.invoke(context, textRenderer, module.name(),
                        contentLeft + 24, rowTop + 8,
                        enabled ? 0xFFE8F4FF : 0xFFB5C0D0);
                String status = enabled ? "ON" : "OFF";
                drawText.invoke(context, textRenderer, status,
                        left + panelWidth - 48, rowTop + 8,
                        enabled ? 0xFF78D6A4 : 0xFF78869A);
            }
            drawText.invoke(context, textRenderer,
                    "Click a module to toggle it  •  " + modules.size() + " modules",
                    contentLeft + 18, top + panelHeight - 22, 0xFF718198);
        } catch (Throwable error) {
            AirthzCore.log("Airthz screen render failed: " + error);
        }
    }

    public static boolean keyPressed(Object screen, Object keyInput) {
        try {
            int key = ((Number) keyInput.getClass().getMethod("key").invoke(keyInput)).intValue();
            if (key == 256) {
                closeInternal(screen);
                return true;
            }
        } catch (Throwable error) {
            AirthzCore.log("Airthz screen key handler failed: " + error);
        }
        return false;
    }

    public static boolean mouseClicked(Object screen, Object click, boolean doubled) {
        try {
            int button = ((Number) click.getClass().getMethod("button").invoke(click)).intValue();
            if (button != 0) return false;
            double mouseX = ((Number) click.getClass().getMethod("x").invoke(click)).doubleValue();
            double mouseY = ((Number) click.getClass().getMethod("y").invoke(click)).doubleValue();

            Class<?> screenType = Class.forName(SCREEN, false, screen.getClass().getClassLoader());
            int width = readInt(screenType, screen, "field_22789");
            int height = readInt(screenType, screen, "field_22790");
            int panelWidth = Math.min(540, Math.max(320, width - 24));
            int panelHeight = Math.min(420, Math.max(250, height - 24));
            int left = (width - panelWidth) / 2;
            int top = (height - panelHeight) / 2;
            int sidebarWidth = 148;

            if (mouseX >= left + 8 && mouseX <= left + sidebarWidth - 8) {
                AirthzModuleRegistry.Category[] categories = AirthzModuleRegistry.Category.values();
                for (int i = 0; i < categories.length; i++) {
                    int rowTop = top + 68 + i * 34;
                    if (mouseY >= rowTop - 5 && mouseY <= rowTop + 22) {
                        AirthzClientState.getInstance().setSelectedCategory(categories[i]);
                        AirthzProfile.saveQuietly();
                        return true;
                    }
                }
            }

            if (mouseX >= left + sidebarWidth + 12 && mouseX <= left + panelWidth - 14) {
                int rowStart = top + 76;
                int rowHeight = 32;
                int index = (int) ((mouseY - rowStart) / rowHeight);
                List<AirthzModuleRegistry.Module> modules =
                        AirthzModuleRegistry.getInstance().getByCategory(
                                AirthzClientState.getInstance().getSelectedCategory());
                int maxRows = Math.max(1, (panelHeight - 94) / rowHeight);
                if (index >= 0 && index < modules.size() && index < maxRows
                        && mouseY >= rowStart && mouseY < rowStart + maxRows * rowHeight) {
                    AirthzModuleRegistry.getInstance().toggle(modules.get(index).id());
                    return true;
                }
            }
        } catch (Throwable error) {
            AirthzCore.log("Airthz screen mouse handler failed: " + error);
        }
        return false;
    }

    public static void close(Object screen) {
        closeInternal(screen);
    }

    private static void closeInternal(Object screen) {
        try {
            Class<?> screenType = Class.forName(SCREEN, false, screen.getClass().getClassLoader());
            Object client = readObject(screenType, screen, "field_22787");
            setScreen(client, screenType, null);
            AirthzClientState.getInstance().setMenuOpen(false);
        } catch (Throwable error) {
            AirthzCore.log("Unable to close Airthz menu: " + error);
        }
    }

    private static boolean isAirthzScreen(Object screen) {
        return generatedScreenClass != null && generatedScreenClass.isInstance(screen);
    }

    private static Object findClient(Object keyboard) throws Exception {
        for (Class<?> type = keyboard.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getType().getName().equals(MINECRAFT_CLIENT)) {
                    field.setAccessible(true);
                    return field.get(keyboard);
                }
            }
        }
        return null;
    }

    private static Object readScreen(Object client, Class<?> screenType) throws Exception {
        for (Class<?> type = client.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (screenType.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    return field.get(client);
                }
            }
        }
        return null;
    }

    private static void setScreen(Object client, Class<?> screenType, Object value) throws Exception {
        for (Method method : client.getClass().getMethods()) {
            if (method.getParameterCount() == 1
                    && method.getParameterTypes()[0].equals(screenType)) {
                method.invoke(client, value);
                return;
            }
        }
        throw new NoSuchMethodException("MinecraftClient.setScreen(Screen)");
    }

    private static int readInt(Class<?> owner, Object instance, String name) throws Exception {
        Field field = owner.getField(name);
        return field.getInt(instance);
    }

    private static Object readObject(Class<?> owner, Object instance, String name) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    static Class<?> cacheGeneratedScreen(Class<?> type) {
        generatedScreenClass = type;
        return type;
    }
}
