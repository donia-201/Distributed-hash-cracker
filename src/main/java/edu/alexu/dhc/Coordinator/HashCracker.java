
package edu.alexu.dhc.Coordinator;

public class HashCracker {
    public static void main(String[] args) throws Exception {
        // ده كود تجربة سريع عشان تشغلي الـ Coordinator
        System.out.println("Starting Coordinator...");
        
        // شغلي الـ Coordinator بتاعك هنا
        int n = 36;
        int L = 5;
        long totalSize = (long) Math.pow(n, L);
        int chunkSize = 50_000;
        int port = 7777;
        
        Coordinator c = new Coordinator(port, totalSize, chunkSize, 10_000);
        c.start();
    }
}