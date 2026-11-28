package com.agriculture.groundwater.service;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class GroundwaterDataService {
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${groundwater.api.url}")
    private String apiUrl;
    @Value("${groundwater.api.resource-id}")
    private String resourceId;

    public GroundwaterDataService(RestClient.Builder builder, ObjectMapper objectMapper) {
        this.restClient = builder.build();
        this.objectMapper = objectMapper;
    }

    public JsonNode search(String state, String district, int limit) {
        Map<String, String> filters = new LinkedHashMap<>();
        if (state != null && !state.isBlank()) filters.put("State", state.trim());
        if (district != null && !district.isBlank()) filters.put("District", district.trim());
        try {
            UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(apiUrl)
                    .queryParam("resource_id", resourceId)
                    .queryParam("limit", Math.max(1, Math.min(limit, 500)));
            if (!filters.isEmpty()) {
                uriBuilder.queryParam("filters", objectMapper.writeValueAsString(filters));
            }
            URI uri = uriBuilder.build().encode().toUri();
            JsonNode response = restClient.get().uri(uri).retrieve().body(JsonNode.class);
            if (response == null || !response.path("success").asBoolean(false)) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Government groundwater data source returned an unsuccessful response");
            }
            return response;
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to retrieve groundwater data. Check the source URL, resource ID and network connection.", ex);
        }
    }
}
