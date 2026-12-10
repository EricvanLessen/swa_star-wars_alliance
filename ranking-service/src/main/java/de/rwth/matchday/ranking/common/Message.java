package de.rwth.matchday.ranking.common;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Message envelope following CloudEvents 1.0 (structured mode, JSON) - same fields as Message in match-service
 * (branch kafka-database-schedule), so all services share one envelope format.
 */
@Getter
@Setter
public class Message<T> {

    private String type;
    private UUID id = UUID.randomUUID(); // unique id of this message
    private String source = "ranking";
    @JsonFormat(shape = JsonFormat.Shape.STRING) // ISO-8601 compliant format
    private Instant time = Instant.now();
    private T data;
    private String datacontenttype = "application/json";
    private String specversion = "1.0";

    // Extension attributes
    private String traceid = UUID.randomUUID().toString(); // trace id, default: new unique
    private String correlationid; // id which can be used for correlation later if required
    private String group = "matchday";

    public Message() {
    }

    public Message(String type, T payload) {
        this.type = type;
        this.data = payload;
    }

    @Override
    public String toString() {
        return "Message [type=" + type + ", id=" + id + ", time=" + time + ", data=" + data + ", correlationid=" + correlationid + ", traceid=" + traceid + "]";
    }
}
