package edu.alexu.dhc.protocol;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class Message {
    public String type, workerId, hostname, status, chunkId, password, reason, details;
    public Integer availableCores;
    public Long start, end;

    public static Message of(String type) {
        Message m = new Message();
        m.type = type;
        return m;
    }
}