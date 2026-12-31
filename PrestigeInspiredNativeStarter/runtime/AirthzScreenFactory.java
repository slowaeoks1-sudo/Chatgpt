import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Defines a tiny Screen subclass inside Minecraft's own class loader. */
public final class AirthzScreenFactory {
    private static final String GENERATED = "net/minecraft/class_437$AirthzScreen";
    private static final String SCREEN = "net/minecraft/class_437";
    private static final String TEXT = "net/minecraft/class_2561";

    private AirthzScreenFactory() {}

    public static Object create(ClassLoader loader, Class<?> screenType) throws Exception {
        Class<?> generated = AirthzUiBridge.cacheGeneratedScreen(loadOrDefine(loader, screenType));
        Class<?> textType = Class.forName(TEXT.replace("/", "."), false, loader);
        Object title = textType.getMethod("method_43470", String.class).invoke(null, "Airthz");
        Constructor<?> constructor = generated.getConstructor(textType);
        return constructor.newInstance(title);
    }

    private static Class<?> loadOrDefine(ClassLoader loader, Class<?> screenType) throws Exception {
        try {
            return Class.forName(GENERATED.replace('/', '.'), false, loader);
        } catch (ClassNotFoundException ignored) {
            byte[] bytecode = makeScreenClass();
            MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(screenType, MethodHandles.lookup());
            return lookup.defineClass(bytecode);
        }
    }

    private static byte[] makeScreenClass() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER,
                GENERATED, null, SCREEN, null);

        MethodVisitor constructor = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>",
                "(L" + TEXT + ";)V", null, null);
        constructor.visitCode();
        constructor.visitVarInsn(Opcodes.ALOAD, 0);
        constructor.visitVarInsn(Opcodes.ALOAD, 1);
        constructor.visitMethodInsn(Opcodes.INVOKESPECIAL, SCREEN, "<init>",
                "(L" + TEXT + ";)V", false);
        constructor.visitInsn(Opcodes.RETURN);
        constructor.visitMaxs(0, 0);
        constructor.visitEnd();

        MethodVisitor render = writer.visitMethod(Opcodes.ACC_PUBLIC, "method_25394",
                "(Lnet/minecraft/class_332;IIF)V", null, null);
        render.visitCode();
        render.visitVarInsn(Opcodes.ALOAD, 0);
        render.visitVarInsn(Opcodes.ALOAD, 1);
        render.visitVarInsn(Opcodes.ILOAD, 2);
        render.visitVarInsn(Opcodes.ILOAD, 3);
        render.visitVarInsn(Opcodes.FLOAD, 4);
        render.visitMethodInsn(Opcodes.INVOKESTATIC, "AirthzUiBridge", "render",
                "(Ljava/lang/Object;Ljava/lang/Object;IIF)V", false);
        render.visitInsn(Opcodes.RETURN);
        render.visitMaxs(0, 0);
        render.visitEnd();

        MethodVisitor key = writer.visitMethod(Opcodes.ACC_PUBLIC, "method_25404",
                "(Lnet/minecraft/class_11908;)Z", null, null);
        key.visitCode();
        key.visitVarInsn(Opcodes.ALOAD, 0);
        key.visitVarInsn(Opcodes.ALOAD, 1);
        key.visitMethodInsn(Opcodes.INVOKESTATIC, "AirthzUiBridge", "keyPressed",
                "(Ljava/lang/Object;Ljava/lang/Object;)Z", false);
        key.visitInsn(Opcodes.IRETURN);
        key.visitMaxs(0, 0);
        key.visitEnd();

        MethodVisitor mouse = writer.visitMethod(Opcodes.ACC_PUBLIC, "method_25402",
                "(Lnet/minecraft/class_11909;Z)Z", null, null);
        mouse.visitCode();
        mouse.visitVarInsn(Opcodes.ALOAD, 0);
        mouse.visitVarInsn(Opcodes.ALOAD, 1);
        mouse.visitVarInsn(Opcodes.ILOAD, 2);
        mouse.visitMethodInsn(Opcodes.INVOKESTATIC, "AirthzUiBridge", "mouseClicked",
                "(Ljava/lang/Object;Ljava/lang/Object;Z)Z", false);
        mouse.visitInsn(Opcodes.IRETURN);
        mouse.visitMaxs(0, 0);
        mouse.visitEnd();

        MethodVisitor close = writer.visitMethod(Opcodes.ACC_PUBLIC, "method_25419", "()V", null, null);
        close.visitCode();
        close.visitVarInsn(Opcodes.ALOAD, 0);
        close.visitMethodInsn(Opcodes.INVOKESTATIC, "AirthzUiBridge", "close",
                "(Ljava/lang/Object;)V", false);
        close.visitVarInsn(Opcodes.ALOAD, 0);
        close.visitMethodInsn(Opcodes.INVOKESPECIAL, SCREEN, "method_25419", "()V", false);
        close.visitInsn(Opcodes.RETURN);
        close.visitMaxs(0, 0);
        close.visitEnd();

        MethodVisitor pause = writer.visitMethod(Opcodes.ACC_PUBLIC, "method_25421", "()Z", null, null);
        pause.visitCode();
        pause.visitInsn(Opcodes.ICONST_0);
        pause.visitInsn(Opcodes.IRETURN);
        pause.visitMaxs(0, 0);
        pause.visitEnd();

        writer.visitEnd();
        return writer.toByteArray();
    }
}
