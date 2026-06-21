import java.util.*;
import java.io.*;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");
            String input = sc.nextLine();
            if (input == null) break;

            ArrayList<String> tokens = new ArrayList<>();
            ArrayList<Boolean> isLiteral = new ArrayList<>();

            parseToArrayLists(input, tokens, isLiteral);

            if (tokens.isEmpty()) continue;

            String stdoutFile = null;
            String stderrFile = null;
            ArrayList<String> commandTokens = new ArrayList<>();

            for (int i = 0; i < tokens.size(); i++) {
                String token = tokens.get(i);
                if (!isLiteral.get(i) && (token.equals(">") || token.equals("1>"))) {
                    if (i + 1 < tokens.size()) stdoutFile = tokens.get(++i);
                } else if (!isLiteral.get(i) && token.equals("2>")) {
                    if (i + 1 < tokens.size()) stderrFile = tokens.get(++i);
                } else {
                    commandTokens.add(token);
                }
            }

            if (commandTokens.isEmpty()) continue;
            String command = commandTokens.get(0);

            if (command.equals("exit")) break;

            if (command.equals("cd")) {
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
                        System.setProperty("user.dir", dir.getAbsolutePath());
                    } else {
                        System.out.println("cd: " + path + ": No such file or directory");
                    }
                }
            } else {
                try {
                    ProcessBuilder pb = new ProcessBuilder(commandTokens);
                    pb.directory(new File(System.getProperty("user.dir")));

                    if (stdoutFile != null) pb.redirectOutput(new File(stdoutFile));
                    else pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);

                    if (stderrFile != null) pb.redirectError(new File(stderrFile));
                    else pb.redirectError(ProcessBuilder.Redirect.INHERIT);

                    Process p = pb.start();
                    p.waitFor();
                } catch (Exception e) {
                    System.out.println(command + ": command not found");
                }
            }
        }
    }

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

