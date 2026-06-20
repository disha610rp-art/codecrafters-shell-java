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
            java.util.List<Boolean> tokenIsLiteral = new java.util.ArrayList<>();
            StringBuilder currentToken = new StringBuilder();
            boolean inSingleQuotes = false;
            boolean inDoubleQuotes = false;
            boolean inToken = false;
            boolean isLiteral = false; // Tracks if a token contains quoted/escaped chars

            // Parse tokens and keep track of literal status
            for (int i = 0; i < str.length(); i++) {
                char c = str.charAt(i);

                if (c == '\\') {
                    isLiteral = true;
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
                    isLiteral = true;
                } else if (c == '"' && !inSingleQuotes) {
                    inDoubleQuotes = !inDoubleQuotes;
                    inToken = true;
                    isLiteral = true;
                } else if (c == ' ' && !inSingleQuotes && !inDoubleQuotes) {
                    if (inToken) {
                        tokens.add(currentToken.toString());
                        tokenIsLiteral.add(isLiteral);
                        currentToken.setLength(0);
                        inToken = false;
                        isLiteral = false;
                    }
                } else {
                    currentToken.append(c);
                    inToken = true;
                }
            }
            if (inToken) {
                tokens.add(currentToken.toString());
                tokenIsLiteral.add(isLiteral);
            }

            if (tokens.isEmpty()) {
                continue;
            }

            // Look for redirection operator
            String redirectFile = null;
            int redirectIndex = -1;
            for (int i = 0; i < tokens.size() - 1; i++) {
                if (!tokenIsLiteral.get(i) && (tokens.get(i).equals(">") || tokens.get(i).equals("1>"))) {
                    redirectIndex = i;
                    redirectFile = tokens.get(i + 1);
                    break;
                }
            }

            // Strip redirection elements out of command arguments
            if (redirectIndex != -1) {
                tokens.remove(redirectIndex + 1);
                tokens.remove(redirectIndex);
            }

            if (tokens.isEmpty()) {
                continue;
            }

            String command = tokens.get(0);
            if (command.equals("exit")) {
                break;
            }

            java.io.PrintStream out = System.out;
            boolean isRedirected = false;

            // Set up our output stream for redirection
            if (redirectFile != null) {
                java.io.File file = new java.io.File(redirectFile);
                if (file.getParentFile() != null && !file.getParentFile().exists()) {
                    file.getParentFile().mkdirs();
                }
                out = new java.io.PrintStream(new java.io.FileOutputStream(file));
                isRedirected = true;
            }

            try {
                if (command.equals("echo")) {
                    out.println(String.join(" ", tokens.subList(1, tokens.size())));
                } else if (command.equals("pwd")) {
                    out.println(System.getProperty("user.dir"));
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
                        // Error goes directly to terminal
                        System.out.println("cd: " + argument + ": No such file or directory");
                    }
                } else if (command.equals("type")) {
                    String argument = tokens.size() > 1 ? tokens.get(1) : "";
                    if (argument.equals("type") || argument.equals("echo") || argument.equals("exit") || argument.equals("pwd") || argument.equals("cd")) {
                        out.println(argument + " is a shell builtin");
                    } else {
                        String pathEnv = System.getenv("PATH");
                        boolean found = false;
                        if (pathEnv != null) {
                            String[] paths = pathEnv.split(":");
                            for (String dir : paths) {
                                java.io.File file = new java.io.File(dir, argument);
                                if (file.isFile() && file.canExecute()) {
                                    out.println(argument + " is " + file.getAbsolutePath());
                                    found = true;
                                    break;
                                }
                            }
                        }
                        if (!found) {
                            // Error goes directly to terminal
                            System.out.println(argument + ": not found");
                        }
                    }
                } else {
                    String pathEnv = System.getenv("PATH");
                    boolean found = false;

                    java.io.File directFile = new java.io.File(command);
                    if (directFile.isFile() && directFile.canExecute()) {
                        found = true;
                    } else if (pathEnv != null) {
                        String[] paths = pathEnv.split(":");
                        for (String dir : paths) {
                            java.io.File file = new java.io.File(dir, command);
                            if (file.isFile() && file.canExecute()) {
                                found = true;
                                break;
                            }
                        }
                    }

                    if (found) {
                        try {
                            ProcessBuilder pb = new ProcessBuilder(tokens);
                            pb.directory(new java.io.File(System.getProperty("user.dir")));
                            if (isRedirected) {
                                pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
                                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                                pb.redirectOutput(new java.io.File(redirectFile));
                            } else {
                                pb.inheritIO();
                            }
                            Process process = pb.start();
                            process.waitFor();
                        } catch (Exception e) {
                            System.out.println("Error executing command: " + e.getMessage());
                        }
                    } else {
                        // Error goes directly to terminal
                        System.out.println(command + ": not found");
                    }
                }
            } finally {
                // Ensure print stream releases resource cleanly
                if (isRedirected) {
                    out.close();
                }
            }
        }
   }
}

