package edu.alexu.dhc.worker;

import edu.alexu.dhc.protocol.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/** Local smoke-test server only; not the production team Coordinator. */
public class MockCoordinatorMain {
    public static void main(String[] args) throws Exception {
        int port = args.length == 0 ? 5000 : Integer.parseInt(args[0]);
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Mock Coordinator listening on " + port);
            try (Socket s = server.accept();
                    BufferedReader in = new BufferedReader(
                            new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                    BufferedWriter out = new BufferedWriter(
                            new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8))) {
                Message reg = ProtocolCodec.decode(in.readLine());
                System.out.println("Received " + reg.type + " from " + reg.workerId);
                Message ack = Message.of("REGISTERED");
                ack.workerId = reg.workerId;
                ack.status = "OK";
                out.write(ProtocolCodec.encode(ack));
                out.newLine();
                out.flush();
                Message req = ProtocolCodec.decode(in.readLine());
                System.out.println("Received " + req.type);
                Message abort = Message.of("ABORT");
                abort.reason = "SMOKE_TEST_COMPLETE";
                out.write(ProtocolCodec.encode(abort));
                out.newLine();
                out.flush();
                System.out.println("ABORT sent. Test complete.");
            }
        }
    }
}