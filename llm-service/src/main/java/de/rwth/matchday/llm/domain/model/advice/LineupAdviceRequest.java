package de.rwth.matchday.llm.domain.model.advice;

import de.rwth.matchday.llm.domain.model.exception.DuplicateCandidateException;
import de.rwth.matchday.llm.domain.model.exception.InvalidCandidateException;
import de.rwth.matchday.llm.domain.model.exception.InvalidModelAnswerException;
import de.rwth.matchday.llm.domain.model.exception.NotEnoughCandidatesException;

import java.util.*;

/**
 * Value Object: what lineup-service asks for. Also checks the model's answer against the request - the answer of
 * a language model is untrusted input (it may invent ids, repeat players or return too few).
 *
 * @param plannedSingles singles order of a planned lineup (position 1 first) that should be checked, empty if the
 *                       candidates only have to be ranked. May contain players that are no longer candidates
 *                       (not available any more) - they have to be replaced.
 */
public record LineupAdviceRequest(String matchFormat, int playersNeeded, List<Candidate> candidates,
                                  List<UUID> plannedSingles) {

    public LineupAdviceRequest {
        candidates = List.copyOf(candidates);
        plannedSingles = plannedSingles == null ? List.of() : plannedSingles.stream().filter(Objects::nonNull).distinct().toList();
        Set<UUID> ids = new HashSet<>();
        for (Candidate candidate : candidates) {
            if (candidate.playerId() == null) {
                throw new InvalidCandidateException();
            }
            if (!ids.add(candidate.playerId())) {
                throw new DuplicateCandidateException(candidate.playerId());
            }
        }
        if (candidates.size() < playersNeeded) {
            throw new NotEnoughCandidatesException(playersNeeded, candidates.size());
        }
    }

    public LineupAdviceRequest(String matchFormat, int playersNeeded, List<Candidate> candidates) {
        this(matchFormat, playersNeeded, candidates, List.of());
    }

    public boolean checksPlannedLineup() {
        return !plannedSingles.isEmpty();
    }

    public boolean isCandidate(UUID playerId) {
        return candidates.stream().anyMatch(candidate -> candidate.playerId().equals(playerId));
    }

    /**
     * Keeps only ids of candidates (each once, in the model's order).
     *
     * @throws InvalidModelAnswerException if fewer than playersNeeded candidates remain
     */
    public LineupAdvice adviceFrom(List<String> rankedIds, String rationale) {
        Set<UUID> candidateIds = new HashSet<>();
        candidates.forEach(candidate -> candidateIds.add(candidate.playerId()));
        LinkedHashSet<UUID> ranking = new LinkedHashSet<>();
        for (String rankedId : rankedIds) {
            UUID id = parseOrNull(rankedId);
            if (id != null && candidateIds.contains(id)) {
                ranking.add(id);
            }
        }
        if (ranking.size() < playersNeeded) {
            throw new InvalidModelAnswerException("Das Sprachmodell hat nur " + ranking.size() + " gültige Spieler gerankt, benötigt werden " + playersNeeded + ".");
        }
        return new LineupAdvice(new ArrayList<>(ranking), rationale);
    }

    private static UUID parseOrNull(String value) {
        try {
            return UUID.fromString(value.trim());
        } catch (RuntimeException e) {
            return null;
        }
    }
}
