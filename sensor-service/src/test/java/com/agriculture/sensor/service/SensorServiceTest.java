package com.agriculture.sensor.service;

import com.agriculture.sensor.entity.Sensor;
import com.agriculture.sensor.entity.SensorReading;
import com.agriculture.sensor.repository.SensorReadingRepository;
import com.agriculture.sensor.repository.SensorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SensorServiceTest {

    @Mock
    private SensorRepository sensorRepository;

    @Mock
    private SensorReadingRepository readingRepository;

    @InjectMocks
    private SensorService sensorService;

    @Test
    void assignsActiveStatusWhenCreatingSensorWithoutStatus() {
        Sensor sensor = new Sensor();
        when(sensorRepository.save(sensor)).thenReturn(sensor);

        assertSame(sensor, sensorService.createSensor(sensor));
        assertEquals("ACTIVE", sensor.getStatus());
    }

    @Test
    void savesReadingWithFarmIdFromSensorAndUpdatesLastReadingTime() {
        Sensor sensor = new Sensor();
        sensor.setId(5L);
        sensor.setFarmId(12L);
        SensorReading reading = new SensorReading();
        reading.setSensorId(5L);
        reading.setFarmId(999L);
        reading.setValue(42.0);
        reading.setUnit("%");
        when(sensorRepository.findById(5L)).thenReturn(Optional.of(sensor));
        when(sensorRepository.save(sensor)).thenReturn(sensor);
        when(readingRepository.save(reading)).thenReturn(reading);

        SensorReading result = sensorService.addReading(reading);

        assertSame(reading, result);
        assertEquals(12L, reading.getFarmId());
        assertNotNull(sensor.getLastReadingTime());
        verify(sensorRepository).save(sensor);
        verify(readingRepository).save(reading);
    }

    @Test
    void rejectsPercentageReadingAboveOneHundred() {
        SensorReading reading = new SensorReading();
        reading.setSensorId(5L);
        reading.setValue(100.1);
        reading.setUnit("%");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> sensorService.addReading(reading));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(sensorRepository, readingRepository);
    }

    @Test
    void rejectsNonFiniteReading() {
        SensorReading reading = new SensorReading();
        reading.setSensorId(5L);
        reading.setValue(Double.NaN);
        reading.setUnit("C");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> sensorService.addReading(reading));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(sensorRepository, readingRepository);
    }

    @Test
    void rejectsReadingsForUnknownSensor() {
        SensorReading reading = new SensorReading();
        reading.setSensorId(5L);
        reading.setValue(42.0);
        reading.setUnit("%");
        when(sensorRepository.findById(5L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> sensorService.addReading(reading));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(readingRepository, never()).save(any());
    }
}
