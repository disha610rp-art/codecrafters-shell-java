import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        int k = 0;
        while(k==0) {
            System.out.print("$ ");
            Scanner sc = new Scanner(System.in);
            String str = sc.next();
            if (str==null) k=1;
            else System.out.println(str + ": " + "command not found");
        }
    }
}
