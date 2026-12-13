package edu.alexu.dhc.Coordinator;

import java.util.ArrayList;
import java.util.List;

/**
 * Tracks when each worker was last heard from (HEARTBEAT, or any other
 * message - see Coordinator, which calls recordContact() on every command,
 * not just HEARTBEAT itself). Pairs with HeartbeatSender on the worker side:
 * every time HeartbeatSender's "HEARTBEAT" line arrives, Coordinator calls
 * recordContact(workerId) here.
 *
 * Two parallel lists instead of one list of pairs - same worker's id and
 * last-seen time always sit at the same index in both lists.
 */
public class HeartbeatMonitor {

    private final List<String> workerIds = new ArrayList<>();
    private final List<Long> lastSeenTimes = new ArrayList<>();
    private final long timeoutMs;

    public HeartbeatMonitor(long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    /** Call this on every message from a worker, not just HEARTBEAT. */
    public synchronized void recordContact(String workerId) {
        long now = System.currentTimeMillis();
        int index = workerIds.indexOf(workerId);
        if (index == -1) {
            workerIds.add(workerId);
            lastSeenTimes.add(now);
        } else {
            lastSeenTimes.set(index, now);
        }
    }

    public synchronized void remove(String workerId) {
        int index = workerIds.indexOf(workerId);
        if (index != -1) {
            workerIds.remove(index);
            lastSeenTimes.remove(index);
        }
    }

    /** Workers we've heard from before, but not within timeoutMs. */
    public synchronized List<String> findStaleWorkers() {
        List<String> stale = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (int i = 0; i < workerIds.size(); i++) {
            if (now - lastSeenTimes.get(i) >= timeoutMs) {
                stale.add(workerIds.get(i));
            }
        }
        return stale;
    }
}