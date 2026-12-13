package edu.alexu.dhc.Coordinator;

import edu.alexu.dhc.common.CancellationToken;

import java.io.*;
import java.net.*;
import java.util.*;

public class Coordinator {

    private final int initialPort;
    private final ChunkManager chunkManager;
    private final FaultTolerance faultTolerance;
    private final HeartbeatMonitor heartbeatMonitor;
    private final CancellationToken cancellationToken = new CancellationToken();
    private volatile boolean running = true;
    private ServerSocket server;

    // Registered workers' output streams, so broadcastAbort() can push ABORT to
    // everyone immediately instead of waiting for each worker's next message.
    // Plain synchronized ArrayList, no HashMap - fine at this scale.
    private static class WorkerConnection {
        final String workerId;
        final PrintWriter out;
        WorkerConnection(String workerId, PrintWriter out) {
            this.workerId = workerId;
            this.out = out;
        }
    }
    private final List<WorkerConnection> connections = new ArrayList<>();

    public Coordinator(int port, long totalSize, int chunkSize, long leaseMs) {
        this.initialPort = port;
        this.chunkManager = new ChunkManager(totalSize, chunkSize, leaseMs);
        this.faultTolerance = new FaultTolerance(chunkManager);
        this.heartbeatMonitor = new HeartbeatMonitor(leaseMs);
    }

    public void start() throws IOException {
        // 1. Thread لمراقبة الـ timeouts - two independent checks, deliberately:
        //    checkFailures() reclaims a chunk whose per-chunk lease expired;
        //    heartbeatMonitor sweeps for workers that have gone fully silent.
        Thread timeoutThread = new Thread(() -> {
            while (running) {
                try {
                    faultTolerance.checkFailures();
                    for (String workerId : heartbeatMonitor.findStaleWorkers()) {
                        System.out.println("[Timeout] Worker presumed dead: " + workerId);
                        faultTolerance.handleWorkFailure(workerId);
                        heartbeatMonitor.remove(workerId);
                        removeConnection(workerId);
                    }
                    if (faultTolerance.isFound() || faultTolerance.isExhausted()) {
                        running = false;
                        if (server != null) server.close();
                    }
                    Thread.sleep(1000);
                } catch (InterruptedException ignored) {
                } catch (IOException ignored) {
                }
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
        System.out.println("[Coordinator] stopped. Found=" + faultTolerance.getFoundPassword());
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
                        addConnection(workerId, out);
                        heartbeatMonitor.recordContact(workerId); // registering counts as proof of life
                        out.println("OK_REGISTERED");
                        System.out.println("[+] Registered worker: " + workerId);
                        break;

                    case "READY": {
                        heartbeatMonitor.recordContact(workerId);
                        if (cancellationToken.isCancelled()) {
                            out.println("ABORT");
                            break;
                        }
                        Chunk c = faultTolerance.assignChunk(workerId);
                        if (c == null) {
                            out.println("WAIT");
                        } else {
                            out.println("CHUNK " + c.id + " " + c.start + " " + c.end);
                        }
                        break;
                    }

                    case "RESULT": {
                        // RESULT <chunkId> <FOUND|NOTFOUND> [password]
                        heartbeatMonitor.recordContact(workerId);
                        int chunkId = Integer.parseInt(parts[1]);
                        boolean isFound = parts[2].equals("FOUND");
                        String pwd = isFound ? parts[3] : null;
                        faultTolerance.onResult(workerId, chunkId, isFound, pwd);
                        out.println("ACK");
                        if (isFound && cancellationToken.tryCancel()) { // only the FIRST winner broadcasts
                            System.out.println("\n>>> Broadcasting ABORT - password found by " + workerId);
                            broadcastAbort();
                        }
                        break;
                    }

                    case "HEARTBEAT":
                        heartbeatMonitor.recordContact(workerId);
                        faultTolerance.onHeartbeat(workerId);
                        out.println("PONG");
                        break;

                    default:
                        out.println("ERR unknown");
                }
            }
        } catch (IOException e) {
            System.out.println("[-] Worker disconnected: " + workerId);
        } finally {
            if (workerId != null) {
                removeConnection(workerId);
                heartbeatMonitor.remove(workerId);
                faultTolerance.handleWorkFailure(workerId);
            }
        }
    }

    private synchronized void addConnection(String workerId, PrintWriter out) {
        connections.add(new WorkerConnection(workerId, out));
    }

    private synchronized void removeConnection(String workerId) {
        connections.removeIf(c -> c.workerId.equals(workerId));
    }

    /** Pushed to every currently-registered worker the instant a match is confirmed. */
    private void broadcastAbort() {
        List<WorkerConnection> snapshot;
        synchronized (this) {
            snapshot = new ArrayList<>(connections);
        }
        for (WorkerConnection c : snapshot) {
            c.out.println("ABORT");
        }
    }
}