package com.launch.interviewservice.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;

@Service
public class GeminiInterviewAIService {

    private final RestClient client;
    private final String apiKey;
    private final String model;

    public GeminiInterviewAIService(
            RestClient.Builder builder,
            @Value("${gemini.api-key}") String apiKey,
            @Value("${gemini.model:gemini-2.5-flash}") String model) {

        this.client = builder
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();

        this.apiKey = apiKey;
        this.model = model;
    }

    public String firstQuestion(
            String role,
            String type,
            String difficulty,
            String language,
            String projectContext) {

        String prompt =
                "Act as a professional mock interviewer. "
                + "Ask exactly one concise "
                + type
                + " interview question for a "
                + difficulty
                + " candidate targeting the role "
                + role
                + ". Language: "
                + language
                + projectInstruction(projectContext)
                + ". Return only the interview question.";

        return generate(prompt);
    }

    public String followUp(
            String role,
            String type,
            String question,
            String answer,
            int nextNumber,
            String projectContext) {

        String prompt =
                "Act as a professional mock interviewer for the role "
                + role
                + ". Interview type: "
                + type
                + projectInstruction(projectContext)
                + ". Previous question: "
                + question
                + ". Candidate answer: "
                + answer
                + ". Ask exactly one useful contextual follow-up question. "
                + "This is question "
                + nextNumber
                + ". Do not repeat the previous question. "
                + "Return only the next interview question.";

        return generate(prompt);
    }

    public String evaluate(
            String role,
            String transcript,
            String projectContext) {

        String prompt =
                "Evaluate the following mock interview for the target role "
                + role
                + projectInstruction(projectContext)
                + ". "
                + "Return the evaluation using exactly this structure:\n"
                + "SCORE: <0-100>\n"
                + "STRENGTHS:\n"
                + "- item\n"
                + "IMPROVEMENTS:\n"
                + "- item\n"
                + "RECOMMENDED_TOPICS:\n"
                + "- item\n\n"
                + "Be specific, fair, and constructive.\n\n"
                + "INTERVIEW TRANSCRIPT:\n"
                + transcript;

        return generate(prompt);
    }

    private String projectInstruction(String projectContext) {
        return projectContext == null || projectContext.isBlank()
                ? ""
                : ". Ground project questions in this submitted evidence (do not invent details): " + projectContext.trim();
    }

    private String generate(String prompt) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Gemini API key is not configured."
            );
        }

        Map<String, Object> body =
                Map.of(
                        "contents",
                        List.of(
                                Map.of(
                                        "parts",
                                        List.of(
                                                Map.of(
                                                        "text",
                                                        prompt
                                                )
                                        )
                                )
                        )
                );

        JsonNode json =
                client.post()
                        .uri(
                                "/v1beta/models/{model}:generateContent?key={key}",
                                model,
                                apiKey
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class);

        if (json == null) {
            throw new IllegalStateException(
                    "Gemini returned an empty response."
            );
        }

        JsonNode text =
                json.at(
                        "/candidates/0/content/parts/0/text"
                );

        if (text.isMissingNode()
                || text.isNull()
                || text.asText().isBlank()) {

            throw new IllegalStateException(
                    "Gemini returned no interview content."
            );
        }

        return text.asText().trim();
    }
}