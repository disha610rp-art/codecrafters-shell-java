import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        Scanner sc = new Scanner(System.in);
        int k = 0;
        while(k==0) {
            System.out.print("$ ");
            String str = sc.nextLine();
            String[] result = str.split(" ",2);
            if(str.equals("exit")) break;
            if (result.length>1) {
                if(!result[0].equals("echo")){
                    System.out.println(str + ": command not found");
                }
                else {
                System.out.println(result[1]);
                }
            }
            else if(!result[0].equals("echo")) {
                System.out.println(str + ": command not found");
            }
            else {
                k=1;
                System.out.print("$ ");
            }
        }
    }
}
