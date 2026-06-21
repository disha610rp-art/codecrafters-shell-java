import java.util.*;
import java.io.*;

public class Main {
    private static final List<String> BUILTINS = Arrays.asList("echo", "exit", "type", "pwd", "cd", "jobs");
    private record Job(int id, Process process, String command) {}

    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        Scanner sc = new Scanner(System.in);
        List<Job> jobs = new ArrayList<>();
        while (true) {
            reapCompletedJobs(jobs, System.out);
            System.out.print("$ ");
            String input = sc.nextLine();
            if (input == null) break;

            ArrayList<String> tokens = new ArrayList<>();
            ArrayList<Boolean> isLiteral = new ArrayList<>();

            parseToArrayLists(input, tokens, isLiteral);

            if (tokens.isEmpty()) continue;
            String originalCommand = input.trim();

            List<List<String>> pipelineCommands = splitPipeline(tokens, isLiteral);
            if (pipelineCommands.size() > 1) {
                executePipeline(pipelineCommands);
                continue;
            }

            String stdoutFile = null;
            String stderrFile = null;
            boolean stdoutAppend = false;
            boolean stderrAppend = false;
            ArrayList<String> commandTokens = new ArrayList<>();

            for (int i = 0; i < tokens.size(); i++) {
                String token = tokens.get(i);
                if (!isLiteral.get(i) && (token.equals(">") || token.equals("1>"))) {
                    if (i + 1 < tokens.size()) {
                        stdoutFile = tokens.get(++i);
                        stdoutAppend = false;
                    }
                } else if (!isLiteral.get(i) && (token.equals(">>") || token.equals("1>>"))) {
                    if (i + 1 < tokens.size()) {
                        stdoutFile = tokens.get(++i);
                        stdoutAppend = true;
                    }
                } else if (!isLiteral.get(i) && token.equals("2>")) {
                    if (i + 1 < tokens.size()) {
                        stderrFile = tokens.get(++i);
                        stderrAppend = false;
                    }
                } else if (!isLiteral.get(i) && token.equals("2>>")) {
                    if (i + 1 < tokens.size()) {
                        stderrFile = tokens.get(++i);
                        stderrAppend = true;
                    }
                } else {
                    commandTokens.add(token);
                }
            }

            if (commandTokens.isEmpty()) continue;
            boolean background = commandTokens.get(commandTokens.size() - 1).equals("&");
            if (background) {
                commandTokens.remove(commandTokens.size() - 1);
                if (commandTokens.isEmpty()) continue;
            }
            String command = commandTokens.get(0);

            // Shell Built-ins
            List<String> builtins = BUILTINS;

            if (builtins.contains(command)) {
                // Handle redirection for built-ins manually
                PrintStream out = System.out;
                PrintStream err = System.err;
                boolean closeOut = false;
                boolean closeErr = false;

                try {
                    if (stdoutFile != null) {
                        out = new PrintStream(new FileOutputStream(stdoutFile, stdoutAppend));
                        closeOut = true;
                    }
                    if (stderrFile != null) {
                        err = new PrintStream(new FileOutputStream(stderrFile, stderrAppend));
                        closeErr = true;
                    }

                    if (command.equals("exit")) {
                        int status = 0;
                        if (commandTokens.size() > 1) {
                            try { status = Integer.parseInt(commandTokens.get(1)); }
                            catch (NumberFormatException e) {}
                        }
                        System.exit(status);

                    } else if (command.equals("echo")) {
                        for (int i = 1; i < commandTokens.size(); i++) {
                            out.print(commandTokens.get(i));
                            if (i < commandTokens.size() - 1) out.print(" ");
                        }
                        out.println();

                    } else if (command.equals("pwd")) {
                        out.println(System.getProperty("user.dir"));

                    } else if (command.equals("cd")) {
                        if (commandTokens.size() > 1) {
                            String path = commandTokens.get(1);
                            if (path.equals("~")) {
                                path = System.getenv("HOME");
                            }
                            File dir = new File(path);
                            if (!dir.isAbsolute()) {
                                dir = new File(System.getProperty("user.dir"), path);
                            }
                            if (dir.exists() && dir.isDirectory()) {
                                System.setProperty("user.dir", dir.getCanonicalPath());
                            } else {
                                // cd error message
                                err.println("cd: " + path + ": No such file or directory");
                            }
                        }

                    } else if (command.equals("type")) {
                        if (commandTokens.size() > 1) {
                            String target = commandTokens.get(1);
                            if (builtins.contains(target)) {
                                out.println(target + " is a shell builtin");
                            } else {
                                String path = getPath(target);
                                if (path != null) {
                                    out.println(target + " is " + path);
                                } else {
                                    out.println(target + ": not found");
                                }
                            }
                        }
                    } else if (command.equals("jobs")) {
                        for (int i = 0; i < jobs.size(); i++) {
                            Job job = jobs.get(i);
                            char marker = i == jobs.size() - 1 ? '+'
                                    : i == jobs.size() - 2 ? '-' : ' ';
                            boolean running = isJobRunning(job);
                            String status = running ? "Running" : "Done";
                            String displayedCommand = running ? job.command()
                                    : job.command().replaceFirst("\\s*&\\s*$", "");
                            out.printf("[%d]%c  %-24s%s%n", job.id(), marker, status, displayedCommand);
                        }
                        jobs.removeIf(job -> !job.process().isAlive());
                    }
                } finally {
                    if (closeOut && out != null) out.close();
                    if (closeErr && err != null) err.close();
                }
            } else {
                // External Commands
                try {
                    ProcessBuilder pb = new ProcessBuilder(commandTokens);
                    pb.directory(new File(System.getProperty("user.dir")));

                    if (stdoutFile != null) {
                        pb.redirectOutput(stdoutAppend
                                ? ProcessBuilder.Redirect.appendTo(new File(stdoutFile))
                                : ProcessBuilder.Redirect.to(new File(stdoutFile)));
                    }
                    else pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);

                    if (stderrFile != null) {
                        pb.redirectError(stderrAppend
                                ? ProcessBuilder.Redirect.appendTo(new File(stderrFile))
                                : ProcessBuilder.Redirect.to(new File(stderrFile)));
                    }
                    else pb.redirectError(ProcessBuilder.Redirect.INHERIT);

                    Process p = pb.start();
                    if (background) {
                        int jobId = nextJobId(jobs);
                        jobs.add(new Job(jobId, p, originalCommand));
                        System.out.println("[" + jobId + "] " + p.pid());
                    } else {
                        p.waitFor();
                    }
                } catch (Exception e) {
                    System.out.println(command + ": command not found");
                }
            }
        }
    }

    // Helper to find external executables in the system PATH
    private static String getPath(String command) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv != null) {
            String[] paths = pathEnv.split(File.pathSeparator);
            for (String p : paths) {
                File file = new File(p, command);
                if (file.exists() && file.isFile() && file.canExecute()) {
                    return file.getAbsolutePath();
                }
            }
        }
        return null;
    }

    private static void reapCompletedJobs(List<Job> jobs, PrintStream out) {
        for (int i = 0; i < jobs.size(); i++) {
            Job job = jobs.get(i);
            if (isJobRunning(job)) continue;

            char marker = i == jobs.size() - 1 ? '+'
                    : i == jobs.size() - 2 ? '-' : ' ';
            String displayedCommand = job.command().replaceFirst("\\s*&\\s*$", "");
            out.printf("[%d]%c  %-24s%s%n", job.id(), marker, "Done", displayedCommand);
        }
        jobs.removeIf(job -> !job.process().isAlive());
    }

    private static boolean isJobRunning(Job job) {
        try {
            job.process().waitFor(10, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return job.process().isAlive();
    }

    private static int nextJobId(List<Job> jobs) {
        int max = 0;
        for (Job job : jobs) {
            max = Math.max(max, job.id());
        }
        return max + 1;
    }

    private static int findOperator(ArrayList<String> tokens, ArrayList<Boolean> isLiteral, String operator) {
        for (int i = 0; i < tokens.size(); i++) {
            if (!isLiteral.get(i) && tokens.get(i).equals(operator)) {
                return i;
            }
        }
        return -1;
    }

    private static void executePipeline(List<String> leftCommand, List<String> rightCommand) throws Exception {
        boolean leftBuiltin = BUILTINS.contains(leftCommand.get(0));
        boolean rightBuiltin = BUILTINS.contains(rightCommand.get(0));

        if (leftBuiltin && rightBuiltin) {
            ByteArrayOutputStream ignoredLeftOutput = new ByteArrayOutputStream();
            runPipelineBuiltin(leftCommand, ignoredLeftOutput);
            runPipelineBuiltin(rightCommand, System.out);
            return;
        }

        if (leftBuiltin) {
            ProcessBuilder right = new ProcessBuilder(rightCommand);
            right.directory(new File(System.getProperty("user.dir")));
            right.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            right.redirectError(ProcessBuilder.Redirect.INHERIT);

            Process process = right.start();
            try (OutputStream input = process.getOutputStream()) {
                runPipelineBuiltin(leftCommand, input);
            }
            process.waitFor();
            return;
        }

        if (rightBuiltin) {
            ProcessBuilder left = new ProcessBuilder(leftCommand);
            left.directory(new File(System.getProperty("user.dir")));
            left.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            left.redirectError(ProcessBuilder.Redirect.INHERIT);

            Process process = left.start();
            runPipelineBuiltin(rightCommand, System.out);
            process.waitFor();
            return;
        }

        ProcessBuilder left = new ProcessBuilder(leftCommand);
        left.directory(new File(System.getProperty("user.dir")));
        left.redirectError(ProcessBuilder.Redirect.INHERIT);

        ProcessBuilder right = new ProcessBuilder(rightCommand);
        right.directory(new File(System.getProperty("user.dir")));
        right.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        right.redirectError(ProcessBuilder.Redirect.INHERIT);

        List<Process> processes = ProcessBuilder.startPipeline(Arrays.asList(left, right));
        processes.get(processes.size() - 1).waitFor();

        for (Process process : processes) {
            if (process.isAlive()) {
                process.destroy();
                process.waitFor(100, java.util.concurrent.TimeUnit.MILLISECONDS);
                if (process.isAlive()) {
                    process.destroyForcibly();
                }
            }
        }
    }

    private static void executePipeline(List<List<String>> commands) throws Exception {
        if (commands.size() == 2) {
            executePipeline(commands.get(0), commands.get(1));
            return;
        }

        ArrayList<ProcessBuilder> builders = new ArrayList<>();
        for (int i = 0; i < commands.size(); i++) {
            List<String> command = commands.get(i);
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(new File(System.getProperty("user.dir")));
            builder.redirectError(ProcessBuilder.Redirect.INHERIT);
            if (i == commands.size() - 1) {
                builder.redirectOutput(ProcessBuilder.Redirect.INHERIT);
            }
            builders.add(builder);
        }

        List<Process> processes = ProcessBuilder.startPipeline(builders);
        processes.get(processes.size() - 1).waitFor();

        for (Process process : processes) {
            if (process.isAlive()) {
                process.destroy();
                process.waitFor(100, java.util.concurrent.TimeUnit.MILLISECONDS);
                if (process.isAlive()) {
                    process.destroyForcibly();
                }
            }
        }
    }

    private static List<List<String>> splitPipeline(ArrayList<String> tokens, ArrayList<Boolean> isLiteral) {
        ArrayList<List<String>> commands = new ArrayList<>();
        ArrayList<String> current = new ArrayList<>();

        for (int i = 0; i < tokens.size(); i++) {
            if (!isLiteral.get(i) && tokens.get(i).equals("|")) {
                commands.add(current);
                current = new ArrayList<>();
            } else {
                current.add(tokens.get(i));
            }
        }
        commands.add(current);

        for (List<String> command : commands) {
            if (command.isEmpty()) {
                return Collections.singletonList(tokens);
            }
        }
        return commands;
    }

    private static void runPipelineBuiltin(List<String> commandTokens, OutputStream output) {
        PrintStream out = new PrintStream(output, true);
        String command = commandTokens.get(0);

        if (command.equals("echo")) {
            for (int i = 1; i < commandTokens.size(); i++) {
                out.print(commandTokens.get(i));
                if (i < commandTokens.size() - 1) out.print(" ");
            }
            out.println();
        } else if (command.equals("pwd")) {
            out.println(System.getProperty("user.dir"));
        } else if (command.equals("type")) {
            if (commandTokens.size() > 1) {
                String target = commandTokens.get(1);
                if (BUILTINS.contains(target)) {
                    out.println(target + " is a shell builtin");
                } else {
                    String path = getPath(target);
                    if (path != null) {
                        out.println(target + " is " + path);
                    } else {
                        out.println(target + ": not found");
                    }
                }
            }
        }
        out.flush();
    }

    // Preserved parsing logic for quotes, spaces, and backslashes
    private static void parseToArrayLists(String input, ArrayList<String> tokens, ArrayList<Boolean> isLiteral) {
        StringBuilder sb = new StringBuilder();
        boolean inSingle = false, inDouble = false, literal = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
                literal = true;
            } else if (c == '"' && !inSingle) {
                inDouble = !inDouble;
                literal = true;
            } else if (c == '\\' && !inSingle) {
                if (i + 1 < input.length()) {
                    sb.append(input.charAt(++i));
                    literal = true;
                }
            } else if (c == ' ' && !inSingle && !inDouble) {
                if (sb.length() > 0) {
                    tokens.add(sb.toString());
                    isLiteral.add(literal);
                    sb.setLength(0);
                    literal = false;
                }
            } else {
                sb.append(c);
            }
        }
        if (sb.length() > 0) {
            tokens.add(sb.toString());
            isLiteral.add(literal);
        }
   }
}

