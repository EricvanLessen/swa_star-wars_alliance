package de.rwth.matchday.lineup.adapter.in.kafka.lineup;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import jakarta.validation.constraints.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record AvailabilityReceivedEventPayload(@NotNull UUID id, UUID teamId, Set<UUID> availablePlayers, Set<UUID> notSurePlayers){
    public AvailabilityReceivedEventPayload(UUID id, UUID teamId, Set<UUID> availablePlayers, Set<UUID> notSurePlayers) {
      this.id = id;
      this.teamId = teamId;
      this.availablePlayers = availablePlayers;
      this.notSurePlayers = notSurePlayers;
      Validation.validate(this);
    }
    public Availability toAvailability() {
        return new Availability(true, availablePlayers.stream().map(PlayerId::new).collect(Collectors.toSet()));
    }
}
