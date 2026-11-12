package com.launch.learningservice.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Minimal Gemini REST client (no extra dependency): one-shot and streaming
 * (SSE) generation. Configure with GEMINI_API_KEY and optionally GEMINI_MODEL.
 * The key is sent in a header, never in the URL.
 */
@Component
public class GeminiClient {

	/** role is "user" or "model". */
	public record Turn(String role, String text) {
	}

	private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/models/";

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	private final ObjectMapper mapper = new ObjectMapper();

	@Value("${launch.ai.gemini.api-key:}")
	private String apiKey;

	@Value("${launch.ai.gemini.model:gemini-2.5-flash}")
	private String model;

	public boolean configured() {
		return apiKey != null && !apiKey.isBlank();
	}

	public String generate(String systemPrompt, List<Turn> turns, boolean jsonOutput) {
		requireConfigured();
		try {
			HttpRequest request = request(":generateContent", systemPrompt, turns, jsonOutput, Duration.ofSeconds(60));
			HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() / 100 != 2) {
				throw new IllegalStateException("Gemini request failed with HTTP " + response.statusCode());
			}
			String text = extractText(mapper.readTree(response.body()));
			if (text.isBlank()) {
				throw new IllegalStateException("Gemini returned an empty answer");
			}
			return text;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Gemini request interrupted", e);
		} catch (IOException e) {
			throw new IllegalStateException("Gemini request failed: " + e.getClass().getSimpleName(), e);
		}
	}

	/**
	 * Streams text fragments to onText as they arrive. Blocks until the stream
	 * ends.
	 */
	public void stream(String systemPrompt, List<Turn> turns, Consumer<String> onText) {
		requireConfigured();
		try {
			HttpRequest request = request(":streamGenerateContent?alt=sse", systemPrompt, turns, false,
					Duration.ofSeconds(120));
			HttpResponse<Stream<String>> response = http.send(request, HttpResponse.BodyHandlers.ofLines());
			if (response.statusCode() / 100 != 2) {
				response.body().close();
				throw new IllegalStateException("Gemini request failed with HTTP " + response.statusCode());
			}
			try (Stream<String> lines = response.body()) {
				lines.forEach(line -> {
					if (!line.startsWith("data:")) {
						return;
					}
					String json = line.substring(5).trim();
					if (json.isEmpty() || "[DONE]".equals(json)) {
						return;
					}
					try {
						String text = extractText(mapper.readTree(json));
						if (!text.isEmpty()) {
							onText.accept(text);
						}
					} catch (IOException e) {
						throw new UncheckedIOException(e);
					}
				});
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Gemini request interrupted", e);
		} catch (IOException e) {
			throw new IllegalStateException("Gemini request failed: " + e.getClass().getSimpleName(), e);
		}
	}

	private HttpRequest request(String method, String systemPrompt, List<Turn> turns, boolean json, Duration timeout)
			throws IOException {
		ObjectNode body = mapper.createObjectNode();
		body.putObject("systemInstruction").putArray("parts").addObject().put("text", systemPrompt);

		ArrayNode contents = body.putArray("contents");
		for (Turn t : turns) {
			ObjectNode turn = contents.addObject();
			turn.put("role", t.role());
			turn.putArray("parts").addObject().put("text", t.text());
		}

		ObjectNode gen = body.putObject("generationConfig");
		gen.put("temperature", 0.2);
		if (json) {
			gen.put("responseMimeType", "application/json");
		}

		return HttpRequest.newBuilder().uri(URI.create(BASE + model + method)).timeout(timeout)
				.header("Content-Type", "application/json").header("x-goog-api-key", apiKey)
				.POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build();
	}

	private String extractText(JsonNode root) {
		if (root.path("promptFeedback").hasNonNull("blockReason")) {
			throw new IllegalStateException("The question was blocked by the AI provider's safety filter");
		}
		StringBuilder sb = new StringBuilder();
		for (JsonNode part : root.path("candidates").path(0).path("content").path("parts")) {
			if (part.path("thought").asBoolean(false)) {
				continue;
			}
			sb.append(part.path("text").asText(""));
		}
		return sb.toString();
	}

	private void requireConfigured() {
		if (!configured()) {
			throw new IllegalStateException("AI tutor is not configured. Set GEMINI_API_KEY for learning-service.");
		}
	}
}
