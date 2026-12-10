package de.rwth.matchday.common.messages.kafka;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class Message<T> {

    private String type;
    private UUID id = UUID.randomUUID(); // unique id of this message
    private String source;
    @JsonFormat(shape = JsonFormat.Shape.STRING) // ISO-8601 compliant format
    private Instant time = Instant.now();
    private T data;
    private String datacontenttype="application/json";
    private String specversion="1.0";

    // Extension attributes
    //private String traceid = UUID.randomUUID().toString(); // trace id, default: new unique //TODO find usage for this
    private UUID correlationid; // id which can be used for correlation later if required

    private String group;

    public Message() {
    }

    public Message(String type, T payload) {
        this.type = type;
        this.data = payload;
    }

    /**public Message(String type, T payload) {
        this.type = type;
        //this.traceid = traceid;
        this.data = payload;
    }*/

    @Override
    public String toString() {
        return "Message [type=" + type + ", id=" + id + ", time=" + time + ", data=" + data + ", correlationid=" + correlationid + "]";
    }
}
