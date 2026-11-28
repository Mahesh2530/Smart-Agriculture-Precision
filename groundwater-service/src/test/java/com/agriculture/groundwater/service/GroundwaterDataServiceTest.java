package com.agriculture.groundwater.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GroundwaterDataServiceTest {

    @Test
    void searchSendsConfiguredResourceFiltersAndLimit() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GroundwaterDataService service = serviceFor(builder);
        server.expect(request -> {
                    assertEquals("/api/3/action/datastore_search", request.getURI().getPath());
                    assertTrue(request.getURI().getRawQuery().contains("resource_id=resource-1"));
                    assertTrue(request.getURI().getRawQuery().contains("limit=5"));
                    assertTrue(request.getURI().getRawQuery().contains("filters="));
                })
                .andRespond(withSuccess(
                        "{\"success\":true,\"result\":{\"records\":[{\"level\":12}]}}",
                        MediaType.APPLICATION_JSON));

        JsonNode response = service.search(" Andhra Pradesh ", "Anantapur", 5);

        assertTrue(response.path("success").asBoolean());
        assertEquals(12, response.path("result").path("records").get(0).path("level").asInt());
        server.verify();
    }

    @Test
    void mapsUnsuccessfulUpstreamResponseToBadGateway() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GroundwaterDataService service = serviceFor(builder);
        server.expect(request -> assertEquals(
                        "/api/3/action/datastore_search", request.getURI().getPath()))
                .andRespond(withSuccess("{\"success\":false}", MediaType.APPLICATION_JSON));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.search(null, null, 1));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
        server.verify();
    }

    private GroundwaterDataService serviceFor(RestClient.Builder builder) {
        GroundwaterDataService service = new GroundwaterDataService(builder, new ObjectMapper());
        ReflectionTestUtils.setField(service, "apiUrl", "https://example.test/api/3/action/datastore_search");
        ReflectionTestUtils.setField(service, "resourceId", "resource-1");
        return service;
    }
}
