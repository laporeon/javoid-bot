package com.laporeon.javoid.clients;

import com.laporeon.javoid.config.EnvironmentConfiguration;
import com.laporeon.javoid.exceptions.GeminiException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GeminiClient {
    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);
    private static final String ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";
    private static final HttpClient HTTP =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private GeminiClient() {}

    public static CompletableFuture<String> generate(String systemInstruction, String prompt) {
        String apiKey = EnvironmentConfiguration.geminiApiKey().orElse(null);
        if (apiKey == null) {
            log.error("GEMINI_API_KEY is not set or is blank: /resumo command will not work until it is configured.");
            return CompletableFuture.failedFuture(new GeminiException("GEMINI_API_KEY is not configured"));
        }
        String model = EnvironmentConfiguration.geminiModel();

        DataObject body = DataObject.empty()
                .put(
                        "systemInstruction",
                        DataObject.empty()
                                .put(
                                        "parts",
                                        DataArray.empty().add(DataObject.empty().put("text", systemInstruction))))
                .put(
                        "contents",
                        DataArray.empty()
                                .add(DataObject.empty()
                                        .put("role", "user")
                                        .put(
                                                "parts",
                                                DataArray.empty()
                                                        .add(DataObject.empty().put("text", prompt)))));

        HttpRequest request = HttpRequest.newBuilder(URI.create(ENDPOINT.formatted(model)))
                .timeout(Duration.ofSeconds(45))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> parse(response, model));
    }

    private static String parse(HttpResponse<String> response, String model) {
        if (response.statusCode() != 200) {
            log.error(
                    "Gemini API returned HTTP {} | model={} | body={}", response.statusCode(), model, response.body());
            throw new GeminiException("Gemini API returned HTTP " + response.statusCode());
        }

        try {
            DataObject json = DataObject.fromJson(response.body());
            DataArray candidates = json.optArray("candidates").orElse(null);
            if (candidates == null || candidates.isEmpty()) {
                log.error("Gemini API returned no candidates | model={} | body={}", model, response.body());
                throw new GeminiException("Gemini API returned no candidates");
            }

            StringBuilder text = new StringBuilder();
            DataArray parts = candidates.getObject(0).getObject("content").getArray("parts");
            for (int i = 0; i < parts.length(); i++) {
                text.append(parts.getObject(i).getString("text", ""));
            }

            if (text.isEmpty()) {
                log.error("Gemini API returned empty text | model={} | body={}", model, response.body());
                throw new GeminiException("Gemini API returned empty text");
            }
            return text.toString().trim();
        } catch (GeminiException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("Failed to parse Gemini API response | model={} | body={}", model, response.body(), e);
            throw new GeminiException("Failed to parse Gemini API response", e);
        }
    }
}
