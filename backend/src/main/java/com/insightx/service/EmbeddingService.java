package com.insightx.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// turns text into a vector (list of numbers) using an embeddings API.
// these vectors get stored in postgres (pgvector) so we can do similarity search later.
@Service
public class EmbeddingService {

    @Value("${llm.api.key}")
    private String apiKey;

    @Value("${llm.embedding.url}")
    private String embeddingUrl;

    @Value("${llm.embedding.model}")
    private String embeddingModel;

    private final RestTemplate restTemplate = new RestTemplate();

    @SuppressWarnings("unchecked")
    public List<Double> embed(String text) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", embeddingModel);
        body.put("input", text);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + apiKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        Map<String, Object> response = restTemplate.postForObject(embeddingUrl, entity, Map.class);

        List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");
        return (List<Double>) data.get(0).get("embedding");
    }
}
