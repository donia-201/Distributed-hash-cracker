package edu.alexu.dhc.worker;

import java.io.PrintWriter;
import java.util.concurrent.atomic.AtomicBoolean;

/** Sends a HEARTBEAT line periodically over the worker's shared TCP connection. */
public class HeartbeatSender implements Runnable {
    private final String workerId;
    private final PrintWriter out;
    private final long intervalMs;
    private final AtomicBoolean running = new AtomicBoolean(true);

    public HeartbeatSender(String workerId, PrintWriter out) {
        this(workerId, out, 3000);
    }

    public HeartbeatSender(String workerId, PrintWriter out, long intervalMs) {
        if (workerId == null || out == null || intervalMs <= 0) throw new IllegalArgumentException("Invalid heartbeat settings");
        this.workerId = workerId;
        this.out = out;
        this.intervalMs = intervalMs;
    }

    @Override
    public void run() {
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {
                synchronized (out) {
                    out.println("HEARTBEAT");
                    if (out.checkError()) {
                        System.err.println("[Heartbeat] Connection lost for " + workerId);
                        break;
                    }
                }
                Thread.sleep(intervalMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public void stop() { running.set(false); }
}
