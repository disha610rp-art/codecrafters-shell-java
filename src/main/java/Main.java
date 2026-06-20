import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        Scanner sc = new Scanner(System.in);
        int k = 0;
        while(k==0) {
            System.out.print("$ ");
            String str = sc.next();
            if (str.equals("exit")) {
                k=1;
                break;
            }
            else System.out.println(str + ": " + "command not found");
        }
    }
}
