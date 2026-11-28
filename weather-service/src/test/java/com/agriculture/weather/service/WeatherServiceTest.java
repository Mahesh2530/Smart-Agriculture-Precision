package com.agriculture.weather.service;

import com.agriculture.weather.entity.WeatherData;
import com.agriculture.weather.repository.WeatherRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WeatherServiceTest {

    @Mock
    private WeatherRepository weatherRepository;

    @InjectMocks
    private WeatherService weatherService;

    @Test
    void returnsMostRecentItemAsLatestWeather() {
        WeatherData newest = new WeatherData();
        newest.setTemperature(28.0);
        WeatherData older = new WeatherData();
        when(weatherRepository.findTop10ByFarmIdOrderByRecordedAtDesc(9L))
                .thenReturn(List.of(newest, older));

        assertSame(newest, weatherService.getLatestWeather(9L));
    }

    @Test
    void returnsNotFoundWhenNoWeatherExists() {
        when(weatherRepository.findTop10ByFarmIdOrderByRecordedAtDesc(9L))
                .thenReturn(List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> weatherService.getLatestWeather(9L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void storesWeatherData() {
        WeatherData weather = new WeatherData();
        when(weatherRepository.save(weather)).thenReturn(weather);

        assertSame(weather, weatherService.addWeatherData(weather));
        verify(weatherRepository).save(weather);
    }
}
