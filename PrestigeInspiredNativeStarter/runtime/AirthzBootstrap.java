import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.concurrent.atomic.AtomicBoolean;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Runtime core intentionally loaded by the bootstrap class loader.
 * Minecraft's isolated KnotClassLoader can always resolve bootstrap classes,
 * including the injected callback and the generated Screen's UI bridge.
 */
public final class AirthzBootstrap {
    private static final AtomicBoolean HOOK_INSTALLED = new AtomicBoolean(false);

    private AirthzBootstrap() {}

    public static void initialize(Instrumentation inst) {
        log("Bootstrap runtime initialized.");
        try {
            AirthzProfile.initialize();
            AirthzModuleRegistry registry = AirthzModuleRegistry.getInstance();
            log("Module registry ready: " + registry.getAll().size() + " modules.");
            if (HOOK_INSTALLED.compareAndSet(false, true)) {
                inst.addTransformer(new KeyboardTransformer(), true);
                installKeyboardHook(inst);
            }
            log("Airthz bootstrap initialization complete.");
        } catch (Throwable error) {
            log("Bootstrap initialization failed: " + error);
            error.printStackTrace();
        }
    }

    private static void installKeyboardHook(Instrumentation inst) {
        for (Class<?> type : inst.getAllLoadedClasses()) {
            if (!type.getName().equals("net.minecraft.class_309")) continue;
            if (!inst.isModifiableClass(type)) {
                log("Keyboard class is not modifiable.");
                return;
            }
            try {
                inst.retransformClasses(type);
                log("Keyboard input hook installed on " + type.getName());
            } catch (Throwable error) {
                log("Keyboard retransformation failed: " + error);
            }
            return;
        }
        log("Keyboard hook will be applied when Minecraft loads its Keyboard class.");
    }

    /** Called by the transformed Minecraft Keyboard.onKey method. */
    public static void onMinecraftKey(Object keyboard, int action, Object keyInput) {
        try {
            int keyCode = ((Number) keyInput.getClass().getMethod("key").invoke(keyInput)).intValue();
            if (action != 1) return; // GLFW_PRESS only.

            if (keyCode == AirthzClientState.KEY_RIGHT_SHIFT) {
                AirthzUiBridge.toggleFromKeyboard(keyboard);
                return;
            }

            AirthzModuleRegistry registry = AirthzModuleRegistry.getInstance();
            for (AirthzModuleRegistry.Module module : registry.getAll()) {
                int bind = AirthzClientState.getInstance().getModuleKeybind(module.id());
                if (bind == keyCode && bind != AirthzClientState.KEY_UNKNOWN) {
                    registry.toggle(module.id());
                }
            }
        } catch (Throwable error) {
            log("Keyboard callback failed: " + error);
        }
    }

    private static final class KeyboardTransformer implements ClassFileTransformer {
        private static final String TARGET = "net/minecraft/class_309";
        private static final String METHOD = "method_1466";
        private static final String DESCRIPTOR = "(JILnet/minecraft/class_11908;)V";

        @Override
        public byte[] transform(
                Module module, ClassLoader loader, String className,
                Class<?> classBeingRedefined, ProtectionDomain protectionDomain,
                byte[] classfileBuffer) {
            if (!TARGET.equals(className) || classfileBuffer == null) return null;
            try {
                ClassReader reader = new ClassReader(classfileBuffer);
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                boolean[] patched = {false};
                ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
                    @Override
                    public MethodVisitor visitMethod(
                            int access, String name, String descriptor,
                            String signature, String[] exceptions) {
                        MethodVisitor method = super.visitMethod(
                                access, name, descriptor, signature, exceptions);
                        if (!METHOD.equals(name) || !DESCRIPTOR.equals(descriptor)) return method;
                        patched[0] = true;
                        return new MethodVisitor(Opcodes.ASM9, method) {
                            @Override
                            public void visitCode() {
                                super.visitCode();
                                // onKey(long window, int action, KeyInput input):
                                // local 3 = action; local 4 = input.
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.ILOAD, 3);
                                super.visitVarInsn(Opcodes.ALOAD, 4);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC, "AirthzBootstrap",
                                        "onMinecraftKey",
                                        "(Ljava/lang/Object;ILjava/lang/Object;)V", false);
                            }
                        };
                    }
                };
                reader.accept(visitor, 0);
                if (!patched[0]) {
                    log("Keyboard.onKey target method signature was not found.");
                    return null;
                }
                log("Prepared Minecraft Keyboard bytecode hook.");
                return writer.toByteArray();
            } catch (Throwable error) {
                log("Keyboard transformation failed: " + error);
                return null;
            }
        }
    }

    public static void log(String message) {
        try {
            java.nio.file.Files.writeString(
                    java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "AirthzRuntime.log"),
                    "[Airthz] " + message + System.lineSeparator(),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception ignored) {}
    }
}
