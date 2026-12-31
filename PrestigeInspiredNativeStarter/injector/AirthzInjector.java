
import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

public class AirthzInjector {

    public static void main(String[] args) throws Exception {
        System.out.println("==============================");
        System.out.println("       AIRTHZ INJECTOR");
        System.out.println("==============================");

        List<VirtualMachineDescriptor> processes =
                VirtualMachine.list();

        for (VirtualMachineDescriptor process : processes) {
            System.out.println(
                    "PID: " + process.id()
                    + " | " + process.displayName()
            );
        }

        Scanner scanner = new Scanner(System.in);

        System.out.print("\nEnter Minecraft PID: ");
        String pid = scanner.nextLine().trim();

        Path dll = Path.of(
                "build", "Release", "Airthz.dll"
        ).toAbsolutePath();

        Path runtime = Path.of(
                "runtime", "AirthzRuntime-v3.jar"
        ).toAbsolutePath();

        if (!Files.exists(dll) || !Files.exists(runtime)) {
            System.out.println("[Airthz] Required files are missing.");
            return;
        }

        VirtualMachine vm = null;

        try {
            vm = VirtualMachine.attach(pid);

            System.out.println("[Airthz] Attaching native agent...");
            vm.loadAgentPath(dll.toString());

            System.out.println("[Airthz] Loading Java runtime...");
            vm.loadAgent(runtime.toString());

            System.out.println("[Airthz] Runtime loaded successfully!");

        } finally {
            if (vm != null) {
                vm.detach();
            }
        }
    }
}

