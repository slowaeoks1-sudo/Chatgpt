import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

public class AirthzInjector {

    public static void main(String[] args) {
        System.out.println("==============================");
        System.out.println("       AIRTHZ INJECTOR");
        System.out.println("==============================");

        List<VirtualMachineDescriptor> processes = VirtualMachine.list();
        for (VirtualMachineDescriptor process : processes) {
            System.out.println("PID: " + process.id() + " | " + process.displayName());
        }

        Scanner scanner = new Scanner(System.in);
        System.out.print("\nEnter Minecraft PID: ");
        String pid = scanner.nextLine().trim();
        if (pid.isEmpty()) {
            System.out.println("[Airthz] No PID entered.");
            return;
        }

        Path root = resolveRoot();
        if (!Files.isRegularFile(root.resolve(Path.of("build", "Release", "Airthz.dll")))
                && Files.isRegularFile(root.resolve(Path.of("airthz", "build", "Release", "Airthz.dll")))) {
            root = root.resolve("airthz");
        }
        Path dll = root.resolve(Path.of("build", "Release", "Airthz.dll"));
        Path runtime = root.resolve(Path.of("runtime", "AirthzRuntime-v3.jar"));

        if (!Files.isRegularFile(dll) || !Files.isRegularFile(runtime)) {
            System.out.println("[Airthz] Required files are missing.");
            System.out.println("[Airthz] Expected native DLL: " + dll);
            System.out.println("[Airthz] Expected runtime JAR: " + runtime);
            return;
        }

        VirtualMachine vm = null;
        try {
            vm = VirtualMachine.attach(pid);
            System.out.println("[Airthz] Attaching native agent...");
            vm.loadAgentPath(dll.toString());

            System.out.println("[Airthz] Loading Java runtime...");
            vm.loadAgent(runtime.toString());

            System.out.println("[Airthz] Injection completed. Press Right Shift in Minecraft.");
            System.out.println("[Airthz] Runtime log: "
                    + Path.of(System.getProperty("java.io.tmpdir"), "AirthzRuntime.log"));
        } catch (Exception error) {
            System.out.println("[Airthz] Injection failed: " + error);
            error.printStackTrace();
        } finally {
            if (vm != null) {
                try {
                    vm.detach();
                } catch (Exception ignored) {}
            }
        }
    }

    private static Path resolveRoot() {
        String packagedPath = System.getProperty("jpackage.app-path");
        if (packagedPath != null && !packagedPath.isBlank()) {
            Path executable = Path.of(packagedPath).toAbsolutePath();
            if (executable.getParent() != null) return executable.getParent();
        }
        return Path.of(System.getProperty("user.dir")).toAbsolutePath();
    }
}
