package de.rwth.matchday.ranking.adapter.in.web;

/**
 * An id in the request body differs from the id in the path.
 */
class RequestIdMismatchException extends RuntimeException {

    RequestIdMismatchException(String name, Object pathValue, Object bodyValue) {
        super("Die " + name + " im Body (" + bodyValue + ") passt nicht zur " + name + " im Pfad (" + pathValue + ").");
    }
}
