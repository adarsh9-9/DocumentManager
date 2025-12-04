package com.example.DocumentManager.vision;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class VisionService {

    @Value("${google.vision.api-key}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public String extractText(MultipartFile file) throws Exception {

        // 1. Convert file to Base64
        String base64 = Base64.getEncoder().encodeToString(file.getBytes());

        // 2. Build request body
        Map<String, Object> requestBody = Map.of(
                "requests", List.of(
                        Map.of(
                                "image", Map.of("content", base64),
                                "features", List.of(
                                        Map.of("type", "DOCUMENT_TEXT_DETECTION")
                                )
                        )
                )
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> entity =
                new HttpEntity<>(requestBody, headers);

        // 3. Vision API endpoint with API key
        String url = "https://vision.googleapis.com/v1/images:annotate?key=" + apiKey;

        ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                String.class
        );

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Vision API error: " + response.getStatusCode());
        }

        // 4. Parse JSON and extract fullTextAnnotation.text
        String body = response.getBody();
        JsonNode root = objectMapper.readTree(body);

        JsonNode responses = root.path("responses");
        if (!responses.isArray() || responses.isEmpty()) {
            return "";
        }

        JsonNode first = responses.get(0);
        JsonNode fullText = first.path("fullTextAnnotation").path("text");

        if (!fullText.isMissingNode()) {
            return fullText.asText();
        }

        // Fallback: use textAnnotations[0].description
        JsonNode textAnnotations = first.path("textAnnotations");
        if (textAnnotations.isArray() && !textAnnotations.isEmpty()) {
            return textAnnotations.get(0).path("description").asText("");
        }

        return "";
    }
}
