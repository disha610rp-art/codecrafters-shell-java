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

            java.util.List<String> tokens = new java.util.ArrayList<>();
            StringBuilder currentToken = new StringBuilder();
            boolean inSingleQuotes = false;
            boolean inDoubleQuotes = false;
            boolean inToken = false;

            for (int i = 0; i < str.length(); i++) {
                char c = str.charAt(i);

                if (c == '\\') {
                    if (inSingleQuotes) {
                        currentToken.append(c);
                        inToken = true;
                    } else if (inDoubleQuotes) {
                        if (i + 1 < str.length()) {
                            char nextC = str.charAt(i + 1);
                            if (nextC == '\\' || nextC == '"' || nextC == '$' || nextC == '`' || nextC == '\n') {
                                currentToken.append(nextC);
                                i++;
                            } else {
                                currentToken.append(c);
                            }
                        } else {
                            currentToken.append(c);
                        }
                        inToken = true;
                    } else {
                        if (i + 1 < str.length()) {
                            currentToken.append(str.charAt(i + 1));
                            i++;
                        }
                        inToken = true;
                    }
                } else if (c == '\'' && !inDoubleQuotes) {
                    inSingleQuotes = !inSingleQuotes;
                    inToken = true;
                } else if (c == '"' && !inSingleQuotes) {
                    inDoubleQuotes = !inDoubleQuotes;
                    inToken = true;
                } else if (c == ' ' && !inSingleQuotes && !inDoubleQuotes) {
                    if (inToken) {
                        tokens.add(currentToken.toString());
                        currentToken.setLength(0);
                        inToken = false;
                    }
                } else {
                    currentToken.append(c);
                    inToken = true;
                }
            }
            if (inToken) {
                tokens.add(currentToken.toString());
            }

            if (tokens.isEmpty()) {
                continue;
            }

            String command = tokens.get(0);

            if (command.equals("exit")) {
                break;
            } else if (command.equals("echo")) {
                System.out.println(String.join(" ", tokens.subList(1, tokens.size())));
            } else if (command.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            } else if (command.equals("cd")) {
                String argument = tokens.size() > 1 ? tokens.get(1) : "";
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
                String argument = tokens.size() > 1 ? tokens.get(1) : "";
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
                String executablePath = null;

                // First try to check if the command is a direct path to an executable
                java.io.File directFile = new java.io.File(command);
                if (directFile.isFile() && directFile.canExecute()) {
                    found = true;
                    executablePath = directFile.getAbsolutePath();
                } else if (pathEnv != null) {
                    // Otherwise search the PATH directories
                    String[] paths = pathEnv.split(":");
                    for (String dir : paths) {
                        java.io.File file = new java.io.File(dir, command);
                        if (file.isFile() && file.canExecute()) {
                            found = true;
                            executablePath = file.getAbsolutePath();
                            break;
                        }
                    }
                }

                if (found && executablePath != null) {
                    try {
                        // Pass the fully resolved, absolute path so ProcessBuilder executes the right file
                        tokens.set(0, executablePath);
                        ProcessBuilder pb = new ProcessBuilder(tokens);
                        pb.directory(new java.io.File(System.getProperty("user.dir")));
                        pb.inheritIO();
                        Process process = pb.start();
                        process.waitFor();
                    } catch (Exception e) {
                        System.out.println("Error executing command: " + e.getMessage());
                    }
                } else {
                    System.out.println(command + ": not found");
                }
            }
        }
   }
}

