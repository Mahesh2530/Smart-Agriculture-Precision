package com.agriculture.irrigation.service;

import com.agriculture.irrigation.client.CropClient;
import com.agriculture.irrigation.client.SensorClient;
import com.agriculture.irrigation.client.WeatherClient;
import com.agriculture.irrigation.entity.IrrigationRecommendation;
import com.agriculture.irrigation.repository.IrrigationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IrrigationServiceTest {

    @Mock
    private IrrigationRepository irrigationRepository;
    @Mock
    private SensorClient sensorClient;
    @Mock
    private WeatherClient weatherClient;
    @Mock
    private CropClient cropClient;

    @InjectMocks
    private IrrigationService irrigationService;

    private void stubValidInputs() {
        when(sensorClient.getLatestReadings(11L))
                .thenReturn(List.of(Map.of("unit", "%", "value", 25.0)));
        when(weatherClient.getLatestWeather(11L))
                .thenReturn(Map.of("rainfall", 0.0));
        when(cropClient.getCropsByFarm(11L))
                .thenReturn(List.of(Map.of("id", 3, "requiredSoilMoisture", 40.0)));
        when(irrigationRepository.save(any(IrrigationRecommendation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void recommendsIrrigationForLowMoistureAndLowRainfall() {
        stubValidInputs();
        IrrigationRecommendation result = irrigationService.generateRecommendation(11L);

        assertEquals(11L, result.getFarmId());
        assertEquals(3L, result.getCropId());
        assertEquals("IRRIGATION_REQUIRED", result.getIrrigationStatus());
        assertEquals(150.0, result.getRecommendedAmount());
        verify(irrigationRepository).save(result);
    }

    @Test
    void delaysIrrigationWhenHeavyRainfallIsExpected() {
        stubValidInputs();
        when(weatherClient.getLatestWeather(11L))
                .thenReturn(Map.of("rainfall", 10.0));

        IrrigationRecommendation result = irrigationService.generateRecommendation(11L);

        assertEquals("DELAY_IRRIGATION", result.getIrrigationStatus());
        assertEquals(0.0, result.getRecommendedAmount());
    }

    @Test
    void doesNotRecommendIrrigationWhenMoistureIsSufficient() {
        stubValidInputs();
        when(sensorClient.getLatestReadings(11L))
                .thenReturn(List.of(Map.of("unit", "%", "value", 40.0)));

        IrrigationRecommendation result = irrigationService.generateRecommendation(11L);

        assertEquals("NO_IRRIGATION_REQUIRED", result.getIrrigationStatus());
        assertEquals(0.0, result.getRecommendedAmount());
    }

    @Test
    void rejectsFarmWithoutMoistureReadings() {
        when(sensorClient.getLatestReadings(11L)).thenReturn(List.of());
        when(weatherClient.getLatestWeather(11L))
                .thenReturn(Map.of("rainfall", 0.0));
        when(cropClient.getCropsByFarm(11L))
                .thenReturn(List.of(Map.of("id", 3, "requiredSoilMoisture", 40.0)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> irrigationService.generateRecommendation(11L));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, exception.getStatusCode());
        verify(irrigationRepository, never()).save(any());
    }

    @Test
    void rejectsMissingRainfallInsteadOfTreatingItAsZero() {
        when(sensorClient.getLatestReadings(11L))
                .thenReturn(List.of(Map.of("unit", "%", "value", 25.0)));
        when(weatherClient.getLatestWeather(11L)).thenReturn(Map.of());
        when(cropClient.getCropsByFarm(11L))
                .thenReturn(List.of(Map.of("id", 3, "requiredSoilMoisture", 40.0)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> irrigationService.generateRecommendation(11L));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, exception.getStatusCode());
        verify(irrigationRepository, never()).save(any());
    }

    @Test
    void returnsNotFoundWhenThereIsNoSavedRecommendation() {
        when(irrigationRepository.findByFarmIdOrderByCreatedAtDesc(11L))
                .thenReturn(List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> irrigationService.getLatestRecommendation(11L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}
