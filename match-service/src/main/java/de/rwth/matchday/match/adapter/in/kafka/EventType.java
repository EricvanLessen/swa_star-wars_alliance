package de.rwth.matchday.match.adapter.in.kafka;

public enum EventType {
    CreateMatchCommand,
    CreateMatchesCommand,
    FinalizeMatchCommand,
    ConfirmMatchCommand
}
