package edu.alexu.dhc.Coordinator;

public class FaultTolerance {
    private final ChunkManager chunk_manager;

    public FaultTolerance(ChunkManager chunk_manager){
        this.chunk_manager = chunk_manager;
    }

    public void handleWorkFailure(String workerid){
        System.out.println("worker failed" + workerid);
        chunk_manager.onWorkerLost(workerid);
    }

    public void checkFailures(){
        chunk_manager.checkTimeouts();
    }


    public Chunk assignChunk(String workerId) {
        return chunk_manager.assignChunk(workerId);
    }

    public void onResult(String workerId, int chunkId, boolean isFound, String password) {
        chunk_manager.onResult(workerId, chunkId, isFound, password);
    }

    public void onHeartbeat(String workerId) {
        chunk_manager.onHeartbeat(workerId);
    }

    public boolean isFound() {
        return chunk_manager.isFound();
    }

    public String getFoundPassword() {
        return chunk_manager.getFoundPassword();
    }

    public boolean isExhausted() {
        return chunk_manager.isExhausted();
    }
}