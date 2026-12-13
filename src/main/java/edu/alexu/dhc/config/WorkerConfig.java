package edu.alexu.dhc.config;

public record WorkerConfig(String host, int port, String workerId) {
    public static WorkerConfig fromArgs(String[] a) {
        if (a.length != 3)
            throw new IllegalArgumentException("Usage: WorkerMain <host> <port> <worker-id>");
        int p = Integer.parseInt(a[1]);
        if (p < 1 || p > 65535)
            throw new IllegalArgumentException("Invalid port");
        return new WorkerConfig(a[0], p, a[2]);
    }
}