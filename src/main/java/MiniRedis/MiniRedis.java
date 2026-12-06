package MiniRedis;
import java.util.Scanner;

import MiniRedis.storage.MapStore;
import MiniRedis.resp.RespEncoder;
/**
 * MiniRedis
 */
public class MiniRedis {
    public static void main(){
   RespEncoder resp = new RespEncoder();
    while (true){
        System.out.println("1.simple\n2.bulk\n3.error\n4.integer\n5.exit");
        Scanner scanner = new Scanner(System.in);
        String encode;
        long s ;
        int op = scanner.nextInt();
        scanner.nextLine();
        switch (op) {
            case 1:
                System.out.printf("content:");
                encode = scanner.nextLine();
                System.out.println(resp.simple(encode));
                
                continue;
        
            case 2:
                System.out.printf("content:");
                encode = scanner.nextLine();
                System.out.println(resp.bulk(encode));
                
                continue;
        
            case 3:  
                System.out.printf("content:");
                encode = scanner.nextLine();
                System.out.println(resp.error(encode));
                
                continue;
        
            case 4:
                System.out.printf("content:");
                s = scanner.nextLong();
                resp.integer(s);
                scanner.nextLine();
                continue;
        
            case 5:
                System.err.println("exisiting");
                scanner.close();
                return;
                      }

    }
    
}}