package com.klu.service;

import com.klu.entity.Telemetry;
import com.klu.repository.TelemetryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TelemetryServiceTest {

    @Mock
    private TelemetryRepository telemetryRepository;

    @InjectMocks
    private TelemetryService telemetryService;

    @Test
    void assignsRecordedAtWhenMissing() {
        Telemetry telemetry = new Telemetry();
        when(telemetryRepository.save(telemetry)).thenReturn(telemetry);

        Telemetry result = telemetryService.saveTelemetry(telemetry);

        assertSame(telemetry, result);
        assertNotNull(telemetry.getRecordedAt());
        verify(telemetryRepository).save(telemetry);
    }

    @Test
    void preservesProvidedRecordedAt() {
        Telemetry telemetry = new Telemetry();
        LocalDateTime timestamp = LocalDateTime.of(2026, 1, 2, 3, 4);
        telemetry.setRecordedAt(timestamp);
        when(telemetryRepository.save(telemetry)).thenReturn(telemetry);

        telemetryService.saveTelemetry(telemetry);

        assertEquals(timestamp, telemetry.getRecordedAt());
    }

    @Test
    void returnsOptionalLatestTelemetryForField() {
        Telemetry telemetry = new Telemetry();
        when(telemetryRepository.findTopByFieldIdOrderByRecordedAtDesc(6L))
                .thenReturn(Optional.of(telemetry));

        assertEquals(Optional.of(telemetry), telemetryService.getLatestByFieldId(6L));
    }
}
