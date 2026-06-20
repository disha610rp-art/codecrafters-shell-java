import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        System.out.print("$ ");
        Scanner sc = new Scanner(System.in);
        String str = sc.next();
        System.out.print(str+": " + "command not found");
    }
}
