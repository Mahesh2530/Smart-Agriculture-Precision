package com.agriculture.irrigation.service;

import com.agriculture.irrigation.client.CropClient;
import com.agriculture.irrigation.client.SensorClient;
import com.agriculture.irrigation.client.WeatherClient;
import com.agriculture.irrigation.entity.IrrigationRecommendation;
import com.agriculture.irrigation.repository.IrrigationRepository;
import org.springframework.stereotype.Service;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class IrrigationService {

    private final IrrigationRepository irrigationRepository;
    private final SensorClient sensorClient;
    private final WeatherClient weatherClient;
    private final CropClient cropClient;

    public IrrigationService(
            IrrigationRepository irrigationRepository,
            SensorClient sensorClient,
            WeatherClient weatherClient,
            CropClient cropClient) {

        this.irrigationRepository = irrigationRepository;
        this.sensorClient = sensorClient;
        this.weatherClient = weatherClient;
        this.cropClient = cropClient;
    }

    public IrrigationRecommendation generateRecommendation(
            Long farmId) {

        List<Map<String, Object>> readings;
        Map<String, Object> weather;
        List<Map<String, Object>> crops;
        try {
            readings = sensorClient.getLatestReadings(farmId);
            weather = weatherClient.getLatestWeather(farmId);
            crops = cropClient.getCropsByFarm(farmId);
        } catch (FeignException ex) {
            HttpStatus status = ex.status() == 404
                    ? HttpStatus.UNPROCESSABLE_ENTITY
                    : HttpStatus.SERVICE_UNAVAILABLE;
            throw new ResponseStatusException(status,
                    "Required sensor, weather, or crop data could not be retrieved for farm: " + farmId);
        }

        if (readings.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "No sensor readings found for farm: " + farmId);
        }

        if (crops.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "No crop found for farm: " + farmId);
        }

        Double soilMoistureValue = null;
        for (Map<String, Object> reading : readings) {
            Object unitValue = reading.get("unit");
            Object value = reading.get("value");
            if ("%".equals(unitValue) && value instanceof Number number) {
                soilMoistureValue = number.doubleValue();
                break; // upstream endpoint returns newest readings first
            }
        }
        if (soilMoistureValue == null || !Double.isFinite(soilMoistureValue)
                || soilMoistureValue < 0 || soilMoistureValue > 100) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "A valid soil-moisture reading in percent is required for farm: " + farmId);
        }
        double soilMoisture = soilMoistureValue;

        Object rainfallValue = weather == null ? null : weather.get("rainfall");
        if (!(rainfallValue instanceof Number rainfallNumber)
                || !Double.isFinite(rainfallNumber.doubleValue())
                || rainfallNumber.doubleValue() < 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "A valid latest rainfall value is required for farm: " + farmId);
        }
        double rainfall = rainfallNumber.doubleValue();

        Map<String, Object> crop = crops.stream()
                .filter(item -> item.get("requiredSoilMoisture") instanceof Number)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "A crop with requiredSoilMoisture configured is required for farm: " + farmId));

        Long cropId =
                ((Number) crop.get("id")).longValue();

        double requiredMoisture = ((Number) crop.get("requiredSoilMoisture")).doubleValue();
        if (!Double.isFinite(requiredMoisture) || requiredMoisture < 0 || requiredMoisture > 100) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Crop requiredSoilMoisture must be between 0 and 100 percent");
        }

        IrrigationRecommendation recommendation =
                new IrrigationRecommendation();

        recommendation.setFarmId(farmId);
        recommendation.setCropId(cropId);
        recommendation.setSoilMoisture(soilMoisture);
        recommendation.setRainfall(rainfall);

        /*
         * SMART IRRIGATION LOGIC
         */

        if (rainfall >= 10) {

            recommendation.setRecommendation(
                    "Heavy rainfall detected. Delay irrigation."
            );

            recommendation.setIrrigationStatus(
                    "DELAY_IRRIGATION"
            );

            recommendation.setRecommendedAmount(0.0);

        } else if (soilMoisture < requiredMoisture
                && rainfall < 5) {

            recommendation.setRecommendation(
                    "Soil moisture is low. Irrigation required."
            );

            recommendation.setIrrigationStatus(
                    "IRRIGATION_REQUIRED"
            );

            recommendation.setRecommendedAmount(
                    calculateWaterAmount(
                            requiredMoisture,
                            soilMoisture
                    )
            );

        } else {

            recommendation.setRecommendation(
                    "Soil moisture is sufficient. No irrigation required."
            );

            recommendation.setIrrigationStatus(
                    "NO_IRRIGATION_REQUIRED"
            );

            recommendation.setRecommendedAmount(0.0);
        }

        return irrigationRepository.save(
                recommendation
        );
    }

    private double calculateWaterAmount(
            double requiredMoisture,
            double currentMoisture) {

        double deficit =
                requiredMoisture - currentMoisture;

        if (deficit <= 0) {
            return 0.0;
        }

        return deficit * 10;
    }

    public List<IrrigationRecommendation>
    getFarmRecommendations(Long farmId) {

        return irrigationRepository
                .findByFarmIdOrderByCreatedAtDesc(farmId);
    }

    public IrrigationRecommendation
    getLatestRecommendation(Long farmId) {

        List<IrrigationRecommendation> list =
                irrigationRepository
                        .findByFarmIdOrderByCreatedAtDesc(
                                farmId
                        );

        if (list.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No irrigation recommendation found for farm: " + farmId);
        }

        return list.get(0);
    }
}