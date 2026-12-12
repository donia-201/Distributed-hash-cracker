/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.alexu.dhc.Coordinator;

/**
 *
 * @author Mega Store
 */


import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class Coordinator {

    private final int initialPort;
    private final ChunkManager chunkManager;
    private volatile boolean running = true;
    private ServerSocket server;

    public Coordinator(int port, long totalSize, int chunkSize, long leaseMs) {
        this.initialPort = port;
        this.chunkManager = new ChunkManager(totalSize, chunkSize, leaseMs);
    }

    public void start() throws IOException {
        // 1. Thread لمراقبة الـ timeouts
        Thread timeoutThread = new Thread(() -> {
            while (running) {
                try {
                    chunkManager.checkTimeouts();
                    if (chunkManager.isFound() || chunkManager.isExhausted()) {
                        Thread.sleep(1000);
                        running = false;
                    }
                    Thread.sleep(1000);
                } catch (InterruptedException ignored) {}
            }
        });
        timeoutThread.start();

        // 2. محاولة فتح البورت (لو مشغول، نزود الرقم)
        int currentPort = initialPort;
        while (true) {
            try {
                server = new ServerSocket(currentPort);
                System.out.println("[Coordinator] listening on port " + currentPort);
                break; // نجحنا، اخرج من الـ loop
            } catch (IOException e) {
                System.out.println("[Coordinator] Port " + currentPort + " is busy. Trying " + (currentPort + 1) + "...");
                currentPort++;
            }
        }

        // 3. الـ loop الرئيسي لاستقبال الـ Workers
        while (running) {
            try {
                Socket s = server.accept();
                new Thread(() -> handleWorker(s)).start();
            } catch (IOException e) {
                if (!running) break;
            }
        }
        server.close();
        System.out.println("[Coordinator] stopped. Found=" + chunkManager.getFoundPassword());
    }

    private void handleWorker(Socket socket) {
        String workerId = null;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            String line;
            while ((line = in.readLine()) != null) {
                String[] parts = line.trim().split("\\s+");
                String cmd = parts[0];

                switch (cmd) {
                    case "REGISTER":
                        workerId = parts[1];
                        out.println("OK_REGISTERED");
                        System.out.println("[+] Registered worker: " + workerId);
                        break;

                    case "READY": {
                        if (chunkManager.isFound()) {
                            out.println("ABORT");
                            break;
                        }
                        Chunk c = chunkManager.assignChunk(workerId);
                        if (c == null) {
                            out.println("WAIT");
                        } else {
                            out.println("CHUNK " + c.id + " " + c.start + " " + c.end);
                        }
                        break;
                    }

                    case "RESULT": {
                        // RESULT <chunkId> <FOUND|NOTFOUND> [password]
                        int chunkId = Integer.parseInt(parts[1]);
                        boolean found = parts[2].equals("FOUND");
                        String pwd = found ? parts[3] : null;
                        chunkManager.onResult(workerId, chunkId, found, pwd);
                        out.println("ACK");
                        break;
                    }

                    case "HEARTBEAT":
                        chunkManager.onHeartbeat(workerId);
                        out.println("PONG");
                        break;

                    default:
                        out.println("ERR unknown");
                }
            }
        } catch (IOException e) {
            System.out.println("[-] Worker disconnected: " + workerId);
        } finally {
            if (workerId != null) chunkManager.onWorkerLost(workerId);
        }
    }
}