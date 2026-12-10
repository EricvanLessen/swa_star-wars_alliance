package de.rwth.matchday.ranking.adapter.in.web;

import java.util.UUID;
import java.util.function.Function;

/**
 * Missing ids in a request become null, so that the command validation (Bean Validation) reports them with 400
 * instead of a NullPointerException in the value object.
 */
final class WebIds {

    private WebIds() {
    }

    static <T> T idOrNull(UUID value, Function<UUID, T> constructor) {
        return value == null ? null : constructor.apply(value);
    }
}
