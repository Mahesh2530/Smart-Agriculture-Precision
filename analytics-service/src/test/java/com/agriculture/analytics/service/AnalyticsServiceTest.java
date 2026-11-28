package com.agriculture.analytics.service;

import com.agriculture.analytics.client.CropClient;
import com.agriculture.analytics.client.IrrigationClient;
import com.agriculture.analytics.client.SensorClient;
import com.agriculture.analytics.client.WeatherClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private SensorClient sensorClient;
    @Mock
    private WeatherClient weatherClient;
    @Mock
    private CropClient cropClient;
    @Mock
    private IrrigationClient irrigationClient;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Test
    void dashboardCombinesDataFromAllServices() {
        List<Map<String, Object>> readings = List.of(Map.of("value", 35.0));
        Map<String, Object> weather = Map.of("rainfall", 2.0);
        List<Map<String, Object>> crops = List.of(Map.of("cropName", "Rice"));
        Map<String, Object> irrigation = Map.of("irrigationStatus", "NO_IRRIGATION_REQUIRED");
        when(sensorClient.getLatestReadings(7L)).thenReturn(readings);
        when(weatherClient.getLatestWeather(7L)).thenReturn(weather);
        when(cropClient.getCropsByFarm(7L)).thenReturn(crops);
        when(irrigationClient.getLatestIrrigation(7L)).thenReturn(irrigation);

        Map<String, Object> dashboard = analyticsService.getDashboard(7L);

        assertEquals(7L, dashboard.get("farmId"));
        assertSame(readings, dashboard.get("sensorReadings"));
        assertSame(weather, dashboard.get("weather"));
        assertSame(crops, dashboard.get("crops"));
        assertSame(irrigation, dashboard.get("irrigation"));
    }

    @Test
    void dashboardReportsUnavailableServiceWithoutFailingOtherSections() {
        when(sensorClient.getLatestReadings(7L)).thenThrow(new IllegalStateException("unavailable"));
        when(weatherClient.getLatestWeather(7L)).thenReturn(Map.of("rainfall", 1.0));
        when(cropClient.getCropsByFarm(7L)).thenReturn(List.of());
        when(irrigationClient.getLatestIrrigation(7L)).thenReturn(Map.of());

        Map<String, Object> dashboard = analyticsService.getDashboard(7L);

        assertEquals(false, ((Map<?, ?>) dashboard.get("sensorReadings")).get("available"));
        assertEquals(Map.of("rainfall", 1.0), dashboard.get("weather"));
        assertEquals(List.of(), dashboard.get("crops"));
    }

    @Test
    void summaryUsesSoilDataAndReportsPartialFailure() {
        when(sensorClient.getLatestReadings(7L)).thenReturn(List.of());
        when(weatherClient.getLatestWeather(7L)).thenThrow(new IllegalStateException("offline"));
        when(cropClient.getCropsByFarm(7L)).thenReturn(List.of());
        when(irrigationClient.getLatestIrrigation(7L)).thenReturn(Map.of());

        Map<String, Object> summary = analyticsService.getSummary(7L);

        assertEquals(7L, summary.get("farmId"));
        assertEquals(List.of(), summary.get("soilData"));
        assertEquals(false, ((Map<?, ?>) summary.get("weather")).get("available"));
    }
}
