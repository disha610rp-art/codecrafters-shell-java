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
            if(str==null || (str.equals("exit"))) {
                k=1;
                break;
            }
            if (result.length>1 && str!=null) {
                if(result[0].equals("echo")) {
                    System.out.println(result[1]);
                    continue;
                }
                else if(result[0].equals("type")){
                    if((result[1].equals("type")) || (result[1].equals("echo")) || (result[1].equals("exit")) ) {
                        System.out.println(result[1] + " is a shell builtin");
                    }
                    else System.out.println(result[1]+ ": not found");
                }
            }
            if(!result[0].equals("type")) {
                System.out.println(str + ": not found");
            }
        }
    }
}
