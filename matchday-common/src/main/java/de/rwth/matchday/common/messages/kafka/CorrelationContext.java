package de.rwth.matchday.common.messages.kafka;

import org.slf4j.MDC;

import java.util.UUID;

public class CorrelationContext {
    public static final String MDC_KEY = "correlationId";

    private static final ThreadLocal<String> CORRELATION_ID = new ThreadLocal<>();

    private CorrelationContext() {
        // utility class
    }

    public static void set(String correlationId) {
        CORRELATION_ID.set(correlationId);
        MDC.put(MDC_KEY, correlationId);   // makes it available in every log line
    }

    public static String get() {
        return CORRELATION_ID.get();
    }

    public static void clear() {
        CORRELATION_ID.remove();
        MDC.remove(MDC_KEY);
    }
}
