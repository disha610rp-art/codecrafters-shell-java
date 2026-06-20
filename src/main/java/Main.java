import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");
            String str = sc.nextLine();
            if (str == null) {
                break;
            }

            String[] result = str.split(" ", 2);
            String command = result[0];
            String argument = result.length > 1 ? result[1] : "";

            if (command.equals("exit")) {
                break;
            } else if (command.equals("echo")) {
                System.out.println(argument);
            } else if (command.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            } else if (command.equals("cd")) {
                String target = argument;
                if (target.startsWith("~")) {
                    String home = System.getenv("HOME");
                    target = home + target.substring(1);
                }

                java.nio.file.Path path = java.nio.file.Paths.get(target);
                if (!path.isAbsolute()) {
                    path = java.nio.file.Paths.get(System.getProperty("user.dir")).resolve(path);
                }
                path = path.normalize();

                if (java.nio.file.Files.isDirectory(path)) {
                    System.setProperty("user.dir", path.toString());
                } else {
                    System.out.println("cd: " + argument + ": No such file or directory");
                }
            } else if (command.equals("type")) {
                if (argument.equals("type") || argument.equals("echo") || argument.equals("exit") || argument.equals("pwd") || argument.equals("cd")) {
                    System.out.println(argument + " is a shell builtin");
                } else {
                    String pathEnv = System.getenv("PATH");
                    boolean found = false;
                    if (pathEnv != null) {
                        String[] paths = pathEnv.split(":");
                        for (String dir : paths) {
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
                String pathEnv = System.getenv("PATH");
                boolean found = false;
                if (pathEnv != null) {
                    String[] paths = pathEnv.split(":");
                    for (String dir : paths) {
                        java.io.File file = new java.io.File(dir, command);
                        if (file.isFile() && file.canExecute()) {
                            found = true;
                            try {
                                ProcessBuilder pb = new ProcessBuilder(str.split(" "));
                                pb.directory(new java.io.File(System.getProperty("user.dir")));
                                pb.inheritIO();
                                Process process = pb.start();
                                process.waitFor();
                            } catch (Exception e) {
                                System.out.println("Error executing command: " + e.getMessage());
                            }
                            break;
                        }
                    }
                }
                if (!found) {
                    System.out.println(command + ": not found");
                }
            }
        }
   }
}

