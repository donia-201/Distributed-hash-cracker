package edu.alexu.dhc.protocol;

import com.fasterxml.jackson.databind.ObjectMapper;

public final class ProtocolCodec {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ProtocolCodec() {
    }

    public static String encode(Message m) throws Exception {
        return MAPPER.writeValueAsString(m);
    }

    public static Message decode(String line) throws Exception {
        return MAPPER.readValue(line, Message.class);
    }
}