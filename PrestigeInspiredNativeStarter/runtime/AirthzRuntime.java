import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.security.ProtectionDomain;
import java.util.jar.JarFile;
import java.util.concurrent.atomic.AtomicBoolean;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** System-loader agent entry point and transformer. */
public final class AirthzRuntime {
    private static JarFile bootstrapJar;
    private static final AtomicBoolean HOOK_INSTALLED = new AtomicBoolean(false);

    private AirthzRuntime() {}

    public static synchronized void agentmain(String arguments, Instrumentation instrumentation) {
        try {
            Path jarPath = Path.of(AirthzRuntime.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            bootstrapJar = new JarFile(jarPath.toFile());
            instrumentation.appendToBootstrapClassLoaderSearch(bootstrapJar);

            Class<?> core = Class.forName("AirthzCore", true, null);
            core.getMethod("initialize").invoke(null);

            if (HOOK_INSTALLED.compareAndSet(false, true)) {
                instrumentation.addTransformer(new KeyboardTransformer(), true);
                installKeyboardHook(instrumentation);
            }
            log("Instrumentation runtime initialized.");
        } catch (Throwable error) {
            log("Agent initialization failed: " + error);
            error.printStackTrace();
        }
    }

    private static void installKeyboardHook(Instrumentation instrumentation) {
        for (Class<?> type : instrumentation.getAllLoadedClasses()) {
            if (!type.getName().equals("net.minecraft.class_309")) continue;
            if (!instrumentation.isModifiableClass(type)) {
                log("Keyboard class is not modifiable.");
                return;
            }
            try {
                instrumentation.retransformClasses(type);
                log("Keyboard hook installed on " + type.getName());
            } catch (Throwable error) {
                log("Keyboard retransformation failed: " + error);
            }
            return;
        }
        log("Keyboard hook will be applied when Minecraft loads Keyboard.");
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
                                        Opcodes.INVOKESTATIC, "AirthzCore",
                                        "onMinecraftKey",
                                        "(Ljava/lang/Object;ILjava/lang/Object;)V", false);
                            }
                        };
                    }
                };
                reader.accept(visitor, 0);
                if (!patched[0]) {
                    log("Keyboard.onKey target signature was not found.");
                    return null;
                }
                log("Prepared Keyboard bytecode hook.");
                return writer.toByteArray();
            } catch (Throwable error) {
                log("Keyboard transformation failed: " + error);
                return null;
            }
        }
    }

    private static void log(String message) {
        try {
            java.nio.file.Files.writeString(
                    Path.of(System.getProperty("java.io.tmpdir"), "AirthzRuntime.log"),
                    "[Airthz] " + message + System.lineSeparator(),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception ignored) {}
    }
}
