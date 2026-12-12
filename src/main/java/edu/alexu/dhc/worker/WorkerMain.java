package edu.alexu.dhc.worker;

import edu.alexu.dhc.common.*;
import edu.alexu.dhc.config.WorkerConfig;
import java.util.UUID;

public class WorkerMain {
    public static void main(String[] args) {
        try {
            if (args == null || args.length != 3) {
                String host = "localhost";
                String port = "5000";
                String workerId = "worker-" + UUID.randomUUID().toString().substring(0, 8);
                System.out.println("No valid arguments provided, using defaults: "
                        + host + " " + port + " " + workerId);
                args = new String[] { host, port, workerId };
            }

            WorkerConfig c = WorkerConfig.fromArgs(args);
            // Temporary placeholder. Replace with the real search engine during team
            // integration.
            SearchEngine placeholder = (start, end, token) -> {
                System.out.printf("Search engine not integrated yet; received [%d,%d).%n", start, end);
                return SearchResult.notFound();
            };
            new WorkerNode(c, placeholder).start();
        } catch (Exception e) {
            System.err.println("Worker stopped: " + e.getMessage());
            System.exit(1);
        }
    }
}