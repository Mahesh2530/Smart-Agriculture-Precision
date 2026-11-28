package com.agriculture.crop.service;

import com.agriculture.crop.entity.Crop;
import com.agriculture.crop.repository.CropRepository;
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
class CropServiceTest {

    @Mock
    private CropRepository cropRepository;

    @InjectMocks
    private CropService cropService;

    @Test
    void assignsActiveStatusWhenCreatingCropWithoutStatus() {
        Crop crop = new Crop();
        crop.setCropName("Rice");
        when(cropRepository.save(crop)).thenReturn(crop);

        assertSame(crop, cropService.createCrop(crop));
        assertEquals("ACTIVE", crop.getStatus());
        verify(cropRepository).save(crop);
    }

    @Test
    void preservesExplicitStatusWhenCreatingCrop() {
        Crop crop = new Crop();
        crop.setStatus("PLANNED");
        when(cropRepository.save(crop)).thenReturn(crop);

        cropService.createCrop(crop);

        assertEquals("PLANNED", crop.getStatus());
    }

    @Test
    void returnsNotFoundForMissingCrop() {
        when(cropRepository.findById(8L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> cropService.getCropById(8L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updatesExistingCrop() {
        Crop existing = new Crop();
        existing.setCropName("Old crop");
        Crop updated = new Crop();
        updated.setCropName("Wheat");
        updated.setFarmId(3L);
        updated.setRequiredSoilMoisture(45.0);
        when(cropRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(cropRepository.save(existing)).thenReturn(existing);

        Crop result = cropService.updateCrop(2L, updated);

        assertSame(existing, result);
        assertEquals("Wheat", result.getCropName());
        assertEquals(3L, result.getFarmId());
        assertEquals(45.0, result.getRequiredSoilMoisture());
    }

    @Test
    void deletesExistingCrop() {
        Crop crop = new Crop();
        when(cropRepository.findById(2L)).thenReturn(Optional.of(crop));

        cropService.deleteCrop(2L);

        verify(cropRepository).delete(crop);
    }
}
