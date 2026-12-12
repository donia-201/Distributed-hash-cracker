/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.alexu.dhc.Coordinator;

/**
 *
 * @author Mega Store
 */
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class ChunkManager {

    // معلومات الـ Chunk اللي اتوزعت
    public static class LeaseInfo {
        public final Chunk chunk;
        public final String workerId;
        public volatile long expiryTime;

        public LeaseInfo(Chunk chunk, String workerId, long leaseMs) {
            this.chunk = chunk;
            this.workerId = workerId;
            this.expiryTime = System.currentTimeMillis() + leaseMs;
        }

        public void renew(long leaseMs) {
            this.expiryTime = System.currentTimeMillis() + leaseMs;
        }
    }

    private final BlockingQueue<Chunk> pendingQueue = new LinkedBlockingQueue<>();
    private final ConcurrentHashMap<Integer, LeaseInfo> inProgress = new ConcurrentHashMap<>();
    private final AtomicBoolean found = new AtomicBoolean(false);
    private volatile String foundPassword = null;

    private final long leaseMs;
    private int nextChunkId = 0;

    public ChunkManager(long totalSize, int chunkSize, long leaseMs) {
        this.leaseMs = leaseMs;
        // تقسيم الفضاء [0, totalSize) لـ Chunks
        for (long s = 0; s < totalSize; s += chunkSize) {
            long e = Math.min(s + chunkSize, totalSize);
            pendingQueue.add(new Chunk(nextChunkId++, s, e));
        }
        System.out.println("[ChunkManager] Generated " + nextChunkId + " chunks, totalSize=" + totalSize);
    }

    /** Worker بيطلب شغل — بيرجع null لو مفيش شغل أو لقينا الحل */
    public Chunk assignChunk(String workerId) {
        if (found.get()) return null;
        Chunk c = pendingQueue.poll();
        if (c == null) return null;
        inProgress.put(c.id, new LeaseInfo(c, workerId, leaseMs));
        return c;
    }

    /** Worker رجّع نتيجة */
    public synchronized void onResult(String workerId, int chunkId, boolean isFound, String password) {
        LeaseInfo info = inProgress.remove(chunkId);
        if (info == null) return; // already timed out & reassigned

        if (isFound && found.compareAndSet(false, true)) {
            this.foundPassword = password;
            System.out.println("\n>>> FOUND! password=" + password + " by " + workerId);
        }
    }

    /** Heartbeat بيجدد الـ lease */
    public void onHeartbeat(String workerId) {
        long now = System.currentTimeMillis();
        for (LeaseInfo info : inProgress.values()) {
            if (info.workerId.equals(workerId)) {
                info.renew(leaseMs);
            }
        }
    }

    /** Worker وقع: رجّعي كل شغله للطابور */
    public synchronized void onWorkerLost(String workerId) {
        for (LeaseInfo info : inProgress.values()) {
            if (info.workerId.equals(workerId)) {
                if (inProgress.remove(info.chunk.id) != null) {
                    pendingQueue.add(info.chunk);
                    System.out.println("[Requeue] " + info.chunk + " from lost worker " + workerId);
                }
            }
        }
    }

    /** شوفي الـ leases اللي انتهت ورجّعيها للطابور */
    public synchronized void checkTimeouts() {
        long now = System.currentTimeMillis();
        for (LeaseInfo info : inProgress.values()) {
            if (now > info.expiryTime) {
                if (inProgress.remove(info.chunk.id) != null) {
                    pendingQueue.add(info.chunk);
                    System.out.println("[Timeout] " + info.chunk + " from " + info.workerId + " -> requeued");
                }
            }
        }
    }

    public boolean isFound() { return found.get(); }
    public String getFoundPassword() { return foundPassword; }
    public int pendingCount() { return pendingQueue.size(); }
    public int inProgressCount() { return inProgress.size(); }

    /** هل خلصنا كل حاجة؟ (مفيش pending ولا inProgress) */
    public boolean isExhausted() {
        return pendingQueue.isEmpty() && inProgress.isEmpty();
    }
}