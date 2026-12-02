package com.questdsa.execution;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.questdsa.entity.battle.BattleVerdict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Component("judge0CodeExecutionProvider")
public class Judge0CodeExecutionProvider implements CodeExecutionProvider {

    private static final Logger log = LoggerFactory.getLogger(Judge0CodeExecutionProvider.class);

    @Value("${questdsa.execution.judge0.api-url:https://ce.judge0.com}")
    private String apiUrl;

    @Value("${questdsa.execution.judge0.api-key:}")
    private String apiKey;

    @Value("${questdsa.execution.judge0.rapidapi-host:judge0-ce.p.rapidapi.com}")
    private String rapidApiHost;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final Map<String, Integer> LANGUAGE_IDS = Map.of(
            "java", 91,
            "python", 92,
            "cpp", 54,
            "javascript", 93
    );

    @Override
    public ExecutionResult execute(ExecutionRequest request) {
        if (!isAvailable()) {
            return ExecutionResult.internalError("Judge0 API is not configured or unavailable");
        }

        Integer languageId = LANGUAGE_IDS.get(request.getLanguage().toLowerCase());
        if (languageId == null) {
            return ExecutionResult.internalError("Unsupported language for Judge0: " + request.getLanguage());
        }

        try {
            String endpoint = apiUrl.replaceAll("/+$", "") + "/submissions?base64_encoded=true&wait=true";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (apiKey != null && !apiKey.trim().isEmpty() && !apiKey.contains("your-judge0-api-key")) {
                headers.set("X-RapidAPI-Key", apiKey.trim());
                headers.set("X-RapidAPI-Host", rapidApiHost.trim());
                headers.set("X-Auth-Token", apiKey.trim());
            }

            Map<String, Object> body = new HashMap<>();
            body.put("source_code", toBase64(request.getSourceCode()));
            body.put("language_id", languageId);
            if (request.getStdin() != null) {
                body.put("stdin", toBase64(request.getStdin()));
            }
            if (request.getExpectedOutput() != null) {
                body.put("expected_output", toBase64(request.getExpectedOutput()));
            }
            body.put("cpu_time_limit", Math.max(1.0, request.getTimeLimitMs() / 1000.0));
            body.put("memory_limit", Math.max(128000, request.getMemoryLimitMb() * 1024));

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(endpoint, entity, String.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                log.error("Judge0 returned status: {}", response.getStatusCode());
                return ExecutionResult.internalError("Judge0 execution failed with status " + response.getStatusCode());
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode statusNode = root.get("status");
            int statusId = statusNode != null && statusNode.has("id") ? statusNode.get("id").asInt() : 13;

            String stdout = fromBase64(root.hasNonNull("stdout") ? root.get("stdout").asText() : "");
            String stderr = fromBase64(root.hasNonNull("stderr") ? root.get("stderr").asText() : "");
            String compileOutput = fromBase64(root.hasNonNull("compile_output") ? root.get("compile_output").asText() : "");
            String message = fromBase64(root.hasNonNull("message") ? root.get("message").asText() : "");
            if (stderr.isEmpty() && !message.isEmpty()) {
                stderr = message;
            }

            double timeSeconds = root.hasNonNull("time") ? root.get("time").asDouble() : 0.0;
            int runtimeMs = (int) (timeSeconds * 1000);
            int memoryKb = root.hasNonNull("memory") ? root.get("memory").asInt() : 0;

            BattleVerdict verdict = mapStatusIdToVerdict(statusId);
            ExecutionResult result = new ExecutionResult(verdict, runtimeMs, memoryKb, stdout, stderr);
            result.setCompileOutput(compileOutput);
            result.setStatusId(statusId);
            if (root.hasNonNull("token")) {
                result.setToken(root.get("token").asText());
            }
            return result;

        } catch (Exception e) {
            log.error("Exception invoking Judge0 API: {}", e.getMessage());
            return ExecutionResult.internalError("Judge0 provider connection error: " + e.getMessage());
        }
    }

    private String toBase64(String text) {
        if (text == null) return null;
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private String fromBase64(String b64) {
        if (b64 == null || b64.trim().isEmpty()) return "";
        try {
            return new String(Base64.getDecoder().decode(b64.trim()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return b64;
        }
    }

    private BattleVerdict mapStatusIdToVerdict(int statusId) {
        return switch (statusId) {
            case 1, 2 -> BattleVerdict.RUNNING;
            case 3 -> BattleVerdict.ACCEPTED;
            case 4 -> BattleVerdict.WRONG_ANSWER;
            case 5 -> BattleVerdict.TIME_LIMIT_EXCEEDED;
            case 6 -> BattleVerdict.COMPILATION_ERROR;
            case 7, 8, 9, 10, 11, 12 -> BattleVerdict.RUNTIME_ERROR;
            default -> BattleVerdict.INTERNAL_ERROR;
        };
    }

    @Override
    public boolean isAvailable() {
        if (apiUrl != null && (apiUrl.contains("judge0.com") || apiUrl.contains("localhost") || apiUrl.contains("127.0.0.1"))) {
            return true;
        }
        return apiKey != null && !apiKey.trim().isEmpty() && !apiKey.contains("your-judge0-api-key");
    }

    @Override
    public String getProviderName() {
        return "JUDGE0";
    }
}
