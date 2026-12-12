package edu.alexu.dhc.worker;

import edu.alexu.dhc.common.*;
import edu.alexu.dhc.config.WorkerConfig;
import edu.alexu.dhc.network.CoordinatorClient;
import edu.alexu.dhc.protocol.Message;
import java.net.InetAddress;

public class WorkerNode {
    private final WorkerConfig config;
    private final SearchEngine engine;
    private final CancellationToken cancellation = new CancellationToken();

    public WorkerNode(WorkerConfig c, SearchEngine e) {
        config = c;
        engine = e;
    }

    public void start() throws Exception {
        try (CoordinatorClient client = new CoordinatorClient(config.host(), config.port())) {
            Message reg = Message.of("REGISTER");
            reg.workerId = config.workerId();
            reg.hostname = InetAddress.getLocalHost().getHostName();
            reg.availableCores = Runtime.getRuntime().availableProcessors();
            client.send(reg);
            System.out.println("REGISTER sent; waiting for confirmation...");
            Message ack = client.receive();
            if (!"REGISTERED".equals(ack.type))
                throw new IllegalStateException("Expected REGISTERED, got " + ack.type);
            System.out.println("Registered as " + config.workerId());
            while (!cancellation.isCancelled()) {
                Message req = Message.of("REQUEST_CHUNK");
                req.workerId = config.workerId();
                client.send(req);
                Message msg = client.receive();
                switch (msg.type) {
                    case "CHUNK" -> processChunk(client, msg);
                    case "NO_WORK" -> {
                        System.out.println("No work available; retrying in 2 seconds");
                        Thread.sleep(2000);
                    }
                    case "ABORT" -> {
                        cancellation.cancel();
                        System.out.println("ABORT received; stopping");
                    }
                    case "ERROR" -> throw new IllegalStateException("Coordinator error: " + msg.details);
                    default -> throw new IllegalStateException("Unexpected message: " + msg.type);
                }
            }
        }
    }

    private void processChunk(CoordinatorClient client, Message c) throws Exception {
        if (c.chunkId == null || c.start == null || c.end == null || c.start < 0 || c.end < c.start)
            throw new IllegalArgumentException("Invalid CHUNK");
        System.out.printf("Chunk %s received: [%d,%d)%n", c.chunkId, c.start, c.end);
        SearchResult result = engine.search(c.start, c.end, cancellation);
        if (cancellation.isCancelled())
            return;
        Message reply;
        if (result.found()) {
            reply = Message.of("FOUND");
            reply.password = result.password();
            System.out.println("Match found");
        } else {
            reply = Message.of("CHUNK_COMPLETED");
            System.out.println("Chunk completed");
        }
        reply.workerId = config.workerId();
        reply.chunkId = c.chunkId;
        client.send(reply);
    }
}