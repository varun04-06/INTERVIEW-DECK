package com.interviewdeck.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class GroqService {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper mapper = new ObjectMapper();

    private final String apiKey;
    private final String model;
    private final String apiUrl;

    public GroqService(
            @Value("${groq.api-key}") String apiKey,
            @Value("${groq.model}") String model,
            @Value("${groq.api-url}") String apiUrl
    ) {
        this.apiKey = apiKey;
        this.model = model;
        this.apiUrl = apiUrl;
    }

    private String chat(String prompt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "temperature", 0.7,
                "max_tokens", 1024
        );

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        JsonNode response = restTemplate.postForObject(apiUrl, entity, JsonNode.class);

        return response.path("choices").get(0).path("message").path("content").asText().trim();
    }

    public String generateQuestion(String role, int experience, String category, String difficulty,
                                    String resumeText, String jobDescription) {
        StringBuilder context = new StringBuilder();
        if (resumeText != null && !resumeText.isBlank()) {
            context.append("\nCandidate resume excerpt:\n").append(truncate(resumeText, 2000)).append("\n");
        }
        if (jobDescription != null && !jobDescription.isBlank()) {
            context.append("\nTarget job description:\n").append(truncate(jobDescription, 2000)).append("\n");
        }

        String prompt = String.format("""
                You are a professional technical interviewer.

                Generate ONE %s-level %s interview question for:

                Role: %s
                Experience: %d years
                %s
                If a resume or job description is provided above, tailor the question to the
                candidate's actual background and the target role. Otherwise ask a general
                question appropriate for the role and level.

                Return ONLY the question text, nothing else — no numbering, no preamble.
                """, difficulty.toLowerCase(), category.toLowerCase(), role, experience, context);

        return chat(prompt);
    }

    public Map<String, Object> evaluateAnswer(String question, String answer) {
        String prompt = String.format("""
                You are a senior technical interviewer evaluating a candidate.

                Question:
                %s

                Candidate Answer:
                %s

                Respond with ONLY a valid JSON object (no markdown fences, no extra text) in exactly this shape:
                {
                  "score": <integer 1-10>,
                  "strengths": "<2-3 sentences>",
                  "weaknesses": "<2-3 sentences>",
                  "improvements": "<2-3 sentences>",
                  "ideal_answer": "<a strong model answer, 3-5 sentences>"
                }
                """, question, answer);

        String raw = chat(prompt);

        try {
            JsonNode json = extractJson(raw);
            Map<String, Object> result = new java.util.HashMap<>();
            result.put("score", json.path("score").isMissingNode() || json.path("score").isNull()
                    ? null : json.path("score").asInt());
            result.put("strengths", json.path("strengths").isMissingNode() ? null : json.path("strengths").asText(null));
            result.put("weaknesses", json.path("weaknesses").isMissingNode() ? null : json.path("weaknesses").asText(null));
            result.put("improvements", json.path("improvements").isMissingNode() ? null : json.path("improvements").asText(null));
            result.put("idealAnswer", json.path("ideal_answer").isMissingNode() ? null : json.path("ideal_answer").asText(null));
            return result;
        } catch (Exception e) {
            // Model didn't return clean JSON — keep the raw text rather than losing it.
            Map<String, Object> fallback = new java.util.HashMap<>();
            fallback.put("score", null);
            fallback.put("strengths", raw);
            fallback.put("weaknesses", null);
            fallback.put("improvements", null);
            fallback.put("idealAnswer", null);
            return fallback;
        }
    }

    private JsonNode extractJson(String text) throws Exception {
        Matcher matcher = Pattern.compile("\\{.*\\}", Pattern.DOTALL).matcher(text);
        if (!matcher.find()) {
            throw new IllegalStateException("No JSON object found in model output");
        }
        return mapper.readTree(matcher.group());
    }

    private String truncate(String text, int maxChars) {
        return text.length() <= maxChars ? text : text.substring(0, maxChars);
    }
}
