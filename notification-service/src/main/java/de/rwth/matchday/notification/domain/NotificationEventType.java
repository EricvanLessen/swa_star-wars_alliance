package de.rwth.matchday.notification.domain;

public enum NotificationEventType {
    SCHEDULE_IMPORTED,
    MATCH_SCHEDULED,
    MATCH_RESCHEDULED,
    AVAILABILITY_REQUESTED,
    LINEUP_PUBLISHED,
    LINEUP_UPDATED,
    MATCH_REMINDER
}