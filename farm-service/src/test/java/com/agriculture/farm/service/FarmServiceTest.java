package com.agriculture.farm.service;

import com.agriculture.farm.entity.Farm;
import com.agriculture.farm.exception.FarmNotFoundException;
import com.agriculture.farm.repository.FarmRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FarmServiceTest {

    @Mock
    private FarmRepository farmRepository;

    @InjectMocks
    private FarmService farmService;

    @Test
    void createsFarm() {
        Farm farm = new Farm();
        farm.setFarmName("Green Valley");
        when(farmRepository.save(farm)).thenReturn(farm);

        assertSame(farm, farmService.createFarm(farm));
        verify(farmRepository).save(farm);
    }

    @Test
    void findsFarmById() {
        Farm farm = new Farm();
        when(farmRepository.findById(7L)).thenReturn(Optional.of(farm));

        assertSame(farm, farmService.getFarmById(7L));
    }

    @Test
    void throwsWhenFarmDoesNotExist() {
        when(farmRepository.findById(99L)).thenReturn(Optional.empty());

        FarmNotFoundException exception = assertThrows(
                FarmNotFoundException.class,
                () -> farmService.getFarmById(99L));

        assertEquals("Farm not found with id: 99", exception.getMessage());
    }

    @Test
    void updatesExistingFarm() {
        Farm existing = new Farm();
        existing.setFarmName("Old Name");
        Farm updated = new Farm();
        updated.setFarmerId(3L);
        updated.setFarmName("New Name");
        updated.setArea(12.5);
        when(farmRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(farmRepository.save(existing)).thenReturn(existing);

        Farm result = farmService.updateFarm(4L, updated);

        assertSame(existing, result);
        assertEquals(3L, result.getFarmerId());
        assertEquals("New Name", result.getFarmName());
        assertEquals(12.5, result.getArea());
        verify(farmRepository).save(existing);
    }

    @Test
    void deletesExistingFarm() {
        Farm farm = new Farm();
        when(farmRepository.findById(4L)).thenReturn(Optional.of(farm));

        farmService.deleteFarm(4L);

        verify(farmRepository).delete(farm);
    }
}
