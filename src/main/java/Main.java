import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");
            String str = sc.nextLine();
            if (str == null || str.equals("exit")) {
                break;
            }

            String[] result = str.split(" ", 2);
            String command = result[0];
            String argument = result.length > 1 ? result[1] : "";

            if (command.equals("echo")) {
                System.out.println(argument);
            } else if (command.equals("type")) {
                if (argument.equals("type") || argument.equals("echo") || argument.equals("exit")) {
                    System.out.println(argument + " is a shell builtin");
                } else {
                    String pathEnv = System.getenv("PATH");
                    boolean found = false;
                    if (pathEnv != null) {
                        String[] paths = pathEnv.split(":");
                        for (String dir : paths) {
                            // Using java.io.File directly avoids needing extra imports
                            java.io.File file = new java.io.File(dir, argument);
                            if (file.isFile() && file.canExecute()) {
                                System.out.println(argument + " is " + file.getAbsolutePath());
                                found = true;
                                break;
                            }
                        }
                    }
                    if (!found) {
                        System.out.println(argument + ": not found");
                    }
                }
            } else {
                System.out.println(str + ": not found");
            }
        }
    }
}
