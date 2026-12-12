/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.alexu.dhc.Coordinator;

/**
 *
 * @author Mega Store
 */
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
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
    // Was ConcurrentHashMap<Integer, LeaseInfo> - now a plain synchronized ArrayList.
    // Fine at this scale (a handful of chunks in flight at once).
    private final List<LeaseInfo> inProgress = new ArrayList<>();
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
        synchronized (inProgress) {
            inProgress.add(new LeaseInfo(c, workerId, leaseMs));
        }
        return c;
    }

    /** Worker رجّع نتيجة */
    public void onResult(String workerId, int chunkId, boolean isFound, String password) {
        LeaseInfo info = removeByChunkId(chunkId);
        if (info == null) return; // already timed out & reassigned

        if (isFound && found.compareAndSet(false, true)) {
            this.foundPassword = password;
            System.out.println("\n>>> FOUND! password=" + password + " by " + workerId);
        }
    }

    /** Heartbeat بيجدد الـ lease */
    public void onHeartbeat(String workerId) {
        synchronized (inProgress) {
            for (LeaseInfo info : inProgress) {
                if (info.workerId.equals(workerId)) {
                    info.renew(leaseMs);
                }
            }
        }
    }

    /** Worker وقع: رجّعي كل شغله للطابور */
    public void onWorkerLost(String workerId) {
        List<LeaseInfo> lost = new ArrayList<>();
        synchronized (inProgress) {
            for (LeaseInfo info : inProgress) {
                if (info.workerId.equals(workerId)) lost.add(info);
            }
            inProgress.removeAll(lost);
        }
        for (LeaseInfo info : lost) {
            pendingQueue.add(info.chunk);
            System.out.println("[Requeue] " + info.chunk + " from lost worker " + workerId);
        }
    }

    /** شوفي الـ leases اللي انتهت ورجّعيها للطابور */
    public void checkTimeouts() {
        long now = System.currentTimeMillis();
        List<LeaseInfo> expired = new ArrayList<>();
        synchronized (inProgress) {
            for (LeaseInfo info : inProgress) {
                if (now > info.expiryTime) expired.add(info);
            }
            inProgress.removeAll(expired);
        }
        for (LeaseInfo info : expired) {
            pendingQueue.add(info.chunk);
            System.out.println("[Timeout] " + info.chunk + " from " + info.workerId + " -> requeued");
        }
    }

    private LeaseInfo removeByChunkId(int chunkId) {
        synchronized (inProgress) {
            for (int i = 0; i < inProgress.size(); i++) {
                if (inProgress.get(i).chunk.id == chunkId) {
                    return inProgress.remove(i);
                }
            }
        }
        return null;
    }

    public boolean isFound() { return found.get(); }
    public String getFoundPassword() { return foundPassword; }
    public int pendingCount() { return pendingQueue.size(); }
    public int inProgressCount() { synchronized (inProgress) { return inProgress.size(); } }

    /** هل خلصنا كل حاجة؟ (مفيش pending ولا inProgress) */
    public boolean isExhausted() {
        synchronized (inProgress) {
            return pendingQueue.isEmpty() && inProgress.isEmpty();
        }
    }
}
