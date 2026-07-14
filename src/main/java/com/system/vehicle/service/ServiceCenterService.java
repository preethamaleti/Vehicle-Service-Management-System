package com.system.vehicle.service;

import com.system.vehicle.dto.ServiceCenterDto;
import com.system.vehicle.entity.ServiceCenter;
import com.system.vehicle.exception.VehicleNotFoundException; // reusing Not Found
import com.system.vehicle.mapper.EntityMapper;
import com.system.vehicle.repository.ServiceCenterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ServiceCenterService {

    private final ServiceCenterRepository serviceCenterRepository;
    private final EntityMapper entityMapper;

    public ServiceCenterService(ServiceCenterRepository serviceCenterRepository, EntityMapper entityMapper) {
        this.serviceCenterRepository = serviceCenterRepository;
        this.entityMapper = entityMapper;
    }

    @Transactional
    public ServiceCenterDto createServiceCenter(ServiceCenterDto dto) {
        ServiceCenter center = ServiceCenter.builder()
                .name(dto.getName())
                .address(dto.getAddress())
                .phone(dto.getPhone())
                .build();

        ServiceCenter saved = serviceCenterRepository.save(center);
        return entityMapper.toServiceCenterDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ServiceCenterDto> getAllServiceCenters() {
        return serviceCenterRepository.findAll().stream()
                .map(entityMapper::toServiceCenterDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ServiceCenterDto getServiceCenterById(Long id) {
        ServiceCenter center = serviceCenterRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Service center not found with ID: " + id));
        return entityMapper.toServiceCenterDto(center);
    }

    @Transactional
    public ServiceCenterDto updateServiceCenter(Long id, ServiceCenterDto dto) {
        ServiceCenter center = serviceCenterRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Service center not found with ID: " + id));

        center.setName(dto.getName());
        center.setAddress(dto.getAddress());
        center.setPhone(dto.getPhone());

        ServiceCenter updated = serviceCenterRepository.save(center);
        return entityMapper.toServiceCenterDto(updated);
    }

    @Transactional
    public void deleteServiceCenter(Long id) {
        ServiceCenter center = serviceCenterRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Service center not found with ID: " + id));
        serviceCenterRepository.delete(center);
    }
}
