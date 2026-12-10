package de.rwth.matchday.llm.port.out;

/**
 * Technology independent output port; KI:connect and the mock are replaceable adapters.
 *
 * @throws de.rwth.matchday.llm.application.exception.ExternalServiceUnavailableException if the model cannot be reached
 */
public interface LanguageModelPort {
    String complete(String systemPrompt, String userPrompt);
}
