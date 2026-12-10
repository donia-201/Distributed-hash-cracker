# Worker + Network Starter

## Requirements
- JDK 21 or later (the project compiles with Java 21 compatibility).
- Maven 3.8+.
- IntelliJ IDEA or another Java IDE.

Check installation:
```bash
java -version
mvn -version
```

## Open and build
1. Extract this ZIP.
2. Open the folder containing `pom.xml` in IntelliJ.
3. Set Project SDK to JDK 21 or later.
4. Wait for Maven dependency import.
5. Run:
```bash
mvn clean package
```

## First test (one computer)
This mock server tests TCP, JSON line messages, registration, request, and ABORT. It is only a local smoke test, not the required physical multi-device demo.

Terminal 1:
```bash
mvn exec:java -Dexec.mainClass=edu.alexu.dhc.worker.MockCoordinatorMain
```
Terminal 2:
```bash
mvn exec:java -Dexec.mainClass=edu.alexu.dhc.worker.WorkerMain -Dexec.args="127.0.0.1 5000 worker-01"
```
Expected: Worker connects, registers, receives ABORT, and exits.

## Implemented
- TCP Worker client.
- Newline-delimited JSON (NDJSON).
- REGISTER / REGISTERED.
- REQUEST_CHUNK.
- Handling CHUNK, NO_WORK, ABORT, ERROR.
- Sending FOUND or CHUNK_COMPLETED.
- SearchEngine interface and CancellationToken.

## Not implemented yet
- Real brute-force / SHA-256 SearchEngine.
- Heartbeat scheduling and lease renewal.
- Reconnection policy.
- Production Coordinator.
- Concurrent socket listener during active search. Therefore the one-second global abort requirement is not yet satisfied while a search call is running; this must be added during integration.

## Protocol proposal (must be agreed with Member 3)
Messages: REGISTER, REGISTERED, REQUEST_CHUNK, CHUNK, NO_WORK, HEARTBEAT, CHUNK_COMPLETED, FOUND, ABORT, ERROR.
A CHUNK uses half-open range `[start, end)`.

## Run against the real Coordinator
After Member 3 supplies the server:
```bash
mvn exec:java -Dexec.mainClass=edu.alexu.dhc.worker.WorkerMain -Dexec.args="<COORDINATOR_LAN_IP> 5000 worker-01"
```
Use the Coordinator computer's LAN IP, not `127.0.0.1`, when connecting from another computer. Ensure the server port is allowed through its firewall.

## Package layout
- `common`: SearchEngine, SearchResult, CancellationToken.
- `config`: Worker configuration.
- `network`: TCP client.
- `protocol`: JSON message model and codec.
- `worker`: Worker lifecycle and entry point.

The real SearchEngine must be supplied by the search/parallel engine members. The placeholder currently returns NOT FOUND and does not perform password cracking.


