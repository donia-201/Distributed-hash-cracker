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


 

---

# Core Search Components Implementation

The core search components have been implemented in the `common` package to provide the actual candidate generation, hashing, and brute-force search functionality required by the Worker.

## Implemented Components

### 1. SHA256Hasher.java

Responsible for calculating SHA-256 hashes for candidate strings.

- Uses Java's built-in `MessageDigest` API.
- Encodes input strings using UTF-8.
- Converts the resulting digest into lowercase hexadecimal.
- Produces a 64-character hexadecimal hash.
- Creates a separate `MessageDigest` instance for each hash operation, avoiding shared mutable cryptographic state between calls.

### 2. IndexConverter.java

Responsible for converting between numeric indices and candidate strings.

Implemented methods:

- `indexToCandidate(BigInteger index, String charset, int length)`
  - Converts a numeric index into its corresponding candidate string.
- `candidateToIndex(String candidate, String charset, int length)`
  - Converts a candidate string into its corresponding numeric index.

The implementation uses `BigInteger` to support large search spaces and validates character sets, candidate lengths, and index boundaries.

The default test configuration is:

```text
Character Set: abcdefghijklmnopqrstuvwxyz0123456789
Password Length: 5
Total Candidates: 60466176
Valid Indices: [0, 60466175]
```

### 3. BruteForceSearchEngine.java

Implements the `SearchEngine` interface and performs brute-force searching within an assigned numeric range.

For each candidate index, the engine:

1. Checks the `CancellationToken`.
2. Converts the index into a candidate string using `IndexConverter`.
3. Calculates its SHA-256 hash using `SHA256Hasher`.
4. Compares the calculated hash with the target hash.
5. Returns `SearchResult.found(candidate)` when a match is found.
6. Returns `SearchResult.notFound()` when the assigned range is exhausted.

The engine respects the half-open range convention:

```text
[startInclusive, endExclusive)
```

**Current limitation:** This implementation searches its assigned range sequentially. Multithreaded execution using `ExecutorService` and distribution across multiple physical Workers are separate integration tasks.

### 4. Component Dependencies

The three components work together as follows:

```text
BruteForceSearchEngine
        |
        +------> IndexConverter
        |             |
        |             v
        |       Candidate String
        |
        +------> SHA256Hasher
                      |
                      v
                 SHA-256 Hash
                      |
                      v
               Target Comparison
                      |
                      v
                 SearchResult
```

## Component Validation and Demos

The following demo classes are available in the `common` package.

| File | Purpose |
|---|---|
| `SHA256Demo.java` | Tests SHA-256 hashing independently using an empty string and `z9x2a`. |
| `ComponentValidationDemo.java` | Validates the official test vectors, expected hashes, index conversion, and search-space boundaries. |
| `BruteForceDemo.java` | Tests the integration of SHA-256, Index Conversion, and Brute Force using a known candidate. |
| `BruteForceRangeDemo.java` | Tests a specified search range and exhaustion behavior. Despite its name, the current implementation is sequential and does not yet use multiple threads. |

### Official Test Vectors

The implementation uses the official test vectors from page 3 of the project specification.

| Test Case | Expected Candidate | Expected Index |
|---|---|---:|
| Lower Bound | `aaaaa` | 0 |
| Medium Run | `z9x2a` | 43654176 |
| Upper Bound | `99999` | 60466175 |
| Exhaustion | NOT FOUND | N/A |

The expected SHA-256 hashes are taken directly from the official specification.

## Running the Component Demos

Run all commands from the project root directory containing `pom.xml`.

### Build

```bash
mvn clean package
```

### SHA-256 Demo

```bash
mvn exec:java "-Dexec.mainClass=edu.alexu.dhc.common.SHA256Demo"
```

### Component Validation Demo

```bash
mvn exec:java "-Dexec.mainClass=edu.alexu.dhc.common.ComponentValidationDemo"
```

### Brute Force Demo

```bash
mvn exec:java "-Dexec.mainClass=edu.alexu.dhc.common.BruteForceDemo"
```

### Brute Force Range Demo

```bash
mvn exec:java "-Dexec.mainClass=edu.alexu.dhc.common.BruteForceRangeDemo"
```

The demos validate the components locally without requiring a running Coordinator.

## Integration With the Worker

The intended integration flow is:

```text
Coordinator
    |
    | CHUNK [start, end)
    v
WorkerNode
    |
    | engine.search(start, end, token)
    v
BruteForceSearchEngine
    |
    +------> IndexConverter
    |
    +------> SHA256Hasher
    |
    v
SearchResult
    |
    v
WorkerNode
    |
    +------> FOUND
    |
    +------> CHUNK_COMPLETED
    |
    v
Coordinator
```

The existing `SearchEngine` interface and `WorkerNode` processing flow provide the integration point for the implemented search engine.

**Current integration status:**

- The core search components are implemented and can be tested independently.
- `WorkerMain.java` still initializes a temporary placeholder instead of `BruteForceSearchEngine`.
- The current `Message.java` does not contain `targetHash`, `charset`, or `passwordLength`.
- The final configuration delivery mechanism must be agreed upon with the Coordinator developer before connecting the real engine.
- No changes to the existing Coordinator or protocol responsibilities are included in this contribution.

## Remaining Work for the Team

### 1. Worker Integration

The Worker integration developer should:

- Replace the placeholder in `WorkerMain.java` with the actual `BruteForceSearchEngine`.
- Provide the search configuration, including target hash, character set, and password length.
- Ensure that the received chunk boundaries are passed correctly to `engine.search()`.

### 2. Local Parallel Execution

The search engine currently processes candidates sequentially.

The parallel execution developer should:

- Divide each assigned chunk among the available physical CPU cores.
- Use `ExecutorService` or an equivalent thread-pool implementation.
- Ensure that each thread operates on its own hashing context.
- Coordinate cancellation across all local threads.
- Benchmark single-threaded and multi-threaded performance.

### 3. Asynchronous ABORT Handling

The current `WorkerNode` waits for `engine.search()` to finish before receiving another Coordinator message.

Consequently, it cannot process an incoming `ABORT` message during an active search.

The Worker/network integration developer should:

- Implement a mechanism to receive Coordinator messages while searching.
- Connect incoming `ABORT` messages to the active `CancellationToken`.
- Ensure that local search threads stop promptly.
- Verify the global cancellation requirement of stopping the cluster within one second.

### 4. Coordinator Integration

The Coordinator developer should complete:

- Search-space calculation.
- Dynamic chunk distribution.
- Worker registration.
- Heartbeats and chunk leases.
- Reassignment of unfinished chunks.
- Immediate global ABORT broadcasting when a match is found.

### 5. GUI and Final Demonstration

The GUI should eventually provide a way to enter the target hash, character set, and password length, start the search, and display the search results and Worker status.

The final demonstration must use separate physical devices connected through the local network, as required by the project specification.

---

**Contribution Summary**

This implementation covers the core search components:

- SHA-256 hashing.
- Index Conversion.
- Brute-force range searching.
- Local cancellation support.
- Component-level validation using official test vectors.

Worker integration, local multithreaded execution, Coordinator functionality, fault tolerance, and asynchronous cluster-wide cancellation remain separate team integration responsibilities.

