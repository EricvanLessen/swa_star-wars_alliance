package de.rwth.matchday.llm.adapter.out.llm;

import de.rwth.matchday.llm.port.out.LanguageModelPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Offline adapter for development and tests - its answers are clearly marked and never mistaken for real AI output.
 * llm.mock.delay simulates a slow model (coupling experiments, Ex5 Task 2.2).
 * <p>
 * For lineup prompts it imitates a model with a simple, predictable rule (it reads the prompt format of
 * LineupAdviceService): planned players stay, ordered by singles Bilanz (wins - losses, stable); unavailable planned
 * players are replaced by the remaining candidates. Without a planned order all candidates are ordered by Bilanz,
 * without any Bilanz the given order is kept.
 */
@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "mock", matchIfMissing = true)
public class MockLanguageModelAdapter implements LanguageModelPort {
    static final String MARKER = "[MOCK – KEINE KI-ANTWORT]";
    private static final String UUID_REGEX = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";
    private static final Pattern UUID_PATTERN = Pattern.compile(UUID_REGEX);
    private static final Pattern CANDIDATE_LINE = Pattern.compile("^- playerId: (" + UUID_REGEX + ")(.*)$");
    private static final Pattern PLANNED_LINE = Pattern.compile("^\\d+\\. (" + UUID_REGEX + ").*$");
    private static final Pattern SINGLES_BALANCE = Pattern.compile("Einzel (\\d+):(\\d+)");
    private final long delayMs;

    public MockLanguageModelAdapter(@Value("${llm.mock.delay-ms:0}") long delayMs) {
        this.delayMs = delayMs;
    }

    @Override
    public String complete(String systemPrompt, String userPrompt) {
        simulateThinking();
        Map<String, Integer> candidates = new LinkedHashMap<>(); // id -> singles Bilanz, null if unknown
        List<String> planned = new ArrayList<>();
        for (String line : userPrompt.split("\\R")) {
            Matcher candidate = CANDIDATE_LINE.matcher(line.strip());
            Matcher plannedPlayer = PLANNED_LINE.matcher(line.strip());
            if (candidate.matches()) {
                Matcher balance = SINGLES_BALANCE.matcher(candidate.group(2));
                candidates.put(candidate.group(1), balance.find()
                        ? Integer.parseInt(balance.group(1)) - Integer.parseInt(balance.group(2)) : null);
            } else if (plannedPlayer.matches()) {
                planned.add(plannedPlayer.group(1));
            }
        }
        if (!candidates.isEmpty()) {
            return lineupAnswer(candidates, planned);
        }
        Matcher ids = UUID_PATTERN.matcher(userPrompt);
        if (ids.find()) {
            // unknown prompt with ids: keep their order
            String ranking = ids.reset().results().map(id -> "\"" + id.group() + "\"").distinct().collect(Collectors.joining(", "));
            return "{\"ranking\": [" + ranking + "], \"rationale\": \"" + MARKER + " Reihenfolge der Kandidaten übernommen.\"}";
        }
        return MARKER + " Testaufruf erfolgreich.\n" + userPrompt;
    }

    private static String lineupAnswer(Map<String, Integer> candidates, List<String> planned) {
        boolean withBalance = candidates.values().stream().anyMatch(balance -> balance != null);
        Comparator<String> byBalance = Comparator.comparing((String id) -> candidates.get(id) == null ? 0 : candidates.get(id)).reversed();
        List<String> available = planned.stream().filter(candidates::containsKey).distinct().collect(Collectors.toCollection(ArrayList::new));
        String rationale;
        if (planned.isEmpty()) {
            available.addAll(candidates.keySet());
            if (withBalance) {
                available.sort(byBalance);
            }
            rationale = withBalance ? "Kandidaten nach Einzel-Bilanz sortiert." : "Reihenfolge der Kandidaten übernommen.";
        } else {
            boolean allAvailable = available.size() == planned.size();
            if (withBalance) {
                available.sort(byBalance);
            }
            if (available.equals(planned)) {
                rationale = "Geplante Einzelreihenfolge beibehalten.";
            } else {
                rationale = (withBalance ? "Geplante Spieler nach Einzel-Bilanz sortiert." : "Geplante Reihenfolge beibehalten.")
                        + (allAvailable ? "" : " Nicht verfügbare Spieler durch die nächsten Kandidaten ersetzt.");
            }
        }
        Set<String> ranking = new LinkedHashSet<>(available);
        ranking.addAll(candidates.keySet());
        String ids = ranking.stream().map(id -> "\"" + id + "\"").collect(Collectors.joining(", "));
        return "{\"ranking\": [" + ids + "], \"rationale\": \"" + MARKER + " " + rationale + "\"}";
    }

    private void simulateThinking() {
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
