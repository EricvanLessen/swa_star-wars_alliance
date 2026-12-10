package de.rwth.matchday.lineup.domain.model.lineup;

import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.exception.*;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.domain.service.LineupRules;
import lombok.Getter;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Aggregate Root - the lineup of one team for one match.
 * All rules that only need the lineup itself (R2-R6) are checked here before the state changes.
 * The squad members are kept as a snapshot so that review and rejection can be checked without calling player-service again.
 */
@Getter
public class Lineup {
    private final LineupId id;
    private final MatchId matchId;
    private final UUID scheduleId;
    private final TeamId teamId;
    private final MatchFormat format;
    private final LineupComposition composition;
    private final Set<PlayerId> squadMembers;
    private final PlayerId proposedBy;
    private final Instant proposedAt;
    private LineupStatus status;
    private PlayerId reviewedBy;
    private PlayerId confirmedBy;
    private Instant confirmedAt;
    private PlayerId rejectedBy;
    private RejectionReason rejectionReason;

    /**
     * full constructor - used to reconstitute a lineup (e.g. by a persistence adapter)
     */
    public Lineup(LineupId id, MatchId matchId, UUID scheduleId, TeamId teamId, MatchFormat format, LineupComposition composition,
                  Set<PlayerId> squadMembers, PlayerId proposedBy, Instant proposedAt, LineupStatus status,
                  PlayerId reviewedBy, PlayerId confirmedBy, Instant confirmedAt, PlayerId rejectedBy,
                  RejectionReason rejectionReason) {
        this.id = id;
        this.matchId = matchId;
        this.scheduleId = scheduleId;
        this.teamId = teamId;
        this.format = format;
        this.composition = composition;
        this.squadMembers = Set.copyOf(squadMembers);
        this.proposedBy = proposedBy;
        this.proposedAt = proposedAt;
        this.status = status;
        this.reviewedBy = reviewedBy;
        this.confirmedBy = confirmedBy;
        this.confirmedAt = confirmedAt;
        this.rejectedBy = rejectedBy;
        this.rejectionReason = rejectionReason;
    }

    /**
     * R2-R5 + R6 (only team members propose). Factory method, a lineup always starts as PROPOSED.
     */
    public static Lineup propose(MatchId matchId, Squad squad, Availability availability,
                                 LineupComposition composition, PlayerId proposedBy) {
        return propose(matchId, null, squad, availability, composition, proposedBy);
    }

    public static Lineup propose(MatchId matchId, UUID scheduleId, Squad squad, Availability availability,
                                 LineupComposition composition, PlayerId proposedBy) {
        if (!squad.contains(proposedBy)) {
            throw new NotATeamMemberException(proposedBy, "vorschlagen");
        }
        LineupRules.checkComposition(squad, availability, composition);
        return new Lineup(new LineupId(), matchId, scheduleId, squad.teamId(), squad.format(), composition,
                Set.copyOf(squad.members()), proposedBy, Instant.now(), LineupStatus.PROPOSED,
                null, null, null, null, null);
    }

    /**
     * R6: a second team member checks the proposal (four-eyes principle).
     */
    public void review(PlayerId reviewer) {
        requireTransition(LineupStatus.REVIEWED);
        requireTeamMember(reviewer, "prüfen");
        if (reviewer.equals(proposedBy)) {
            throw new ReviewerMustDifferFromProposerException(reviewer);
        }
        this.reviewedBy = reviewer;
        this.status = LineupStatus.REVIEWED;
    }

    /**
     * R6: the proposer confirms the reviewed lineup; the lineup is final afterwards.
     *
     * @return the domain event that has to be published
     */
    public LineupConfirmed confirm(PlayerId confirmer) {
        requireTransition(LineupStatus.CONFIRMED);
        if (!confirmer.equals(proposedBy)) {
            throw new OnlyProposerCanConfirmException(confirmer, proposedBy);
        }
        this.confirmedBy = confirmer;
        this.confirmedAt = Instant.now();
        this.status = LineupStatus.CONFIRMED;
        return new LineupConfirmed(id, matchId, teamId, format, composition, confirmedBy, confirmedAt, scheduleId);
    }

    /**
     * R6: every team member can reject a lineup that is not confirmed yet.
     */
    public void reject(PlayerId rejecter, RejectionReason reason) {
        requireTransition(LineupStatus.REJECTED);
        requireTeamMember(rejecter, "ablehnen");
        this.rejectedBy = rejecter;
        this.rejectionReason = reason;
        this.status = LineupStatus.REJECTED;
    }

    /**
     * R1 needs to know which lineups still block a new proposal for the same match.
     */
    public boolean isActive() {
        return status != LineupStatus.REJECTED;
    }

    /**
     * Planned lineup: still changeable (by rejecting and proposing again), i.e. neither confirmed nor rejected.
     */
    public boolean isOpen() {
        return status == LineupStatus.PROPOSED || status == LineupStatus.REVIEWED;
    }

    public MatchId availabilityMatchId() {
        return availabilityMatchId(matchId, scheduleId);
    }

    public static MatchId availabilityMatchId(MatchId matchId, UUID scheduleId) {
        return scheduleId == null ? matchId : new MatchId(scheduleId);
    }

    // helpers
    private void requireTransition(LineupStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new IllegalLineupTransitionException(status, target);
        }
    }

    private void requireTeamMember(PlayerId playerId, String action) {
        if (!squadMembers.contains(playerId)) {
            throw new NotATeamMemberException(playerId, action);
        }
    }
}
