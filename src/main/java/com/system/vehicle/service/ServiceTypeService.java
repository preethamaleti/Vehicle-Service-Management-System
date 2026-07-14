package com.system.vehicle.service;

import com.system.vehicle.dto.ServiceTypeDto;
import com.system.vehicle.entity.ServiceType;
import com.system.vehicle.exception.DuplicateEmailException;
import com.system.vehicle.exception.VehicleNotFoundException; // reusing Not Found exceptions or create specific one
import com.system.vehicle.mapper.EntityMapper;
import com.system.vehicle.repository.ServiceTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ServiceTypeService {

    private final ServiceTypeRepository serviceTypeRepository;
    private final EntityMapper entityMapper;

    public ServiceTypeService(ServiceTypeRepository serviceTypeRepository, EntityMapper entityMapper) {
        this.serviceTypeRepository = serviceTypeRepository;
        this.entityMapper = entityMapper;
    }

    @Transactional
    public ServiceTypeDto createServiceType(ServiceTypeDto dto) {
        if (serviceTypeRepository.existsByName(dto.getName())) {
            throw new DuplicateEmailException("Service type already exists with name: " + dto.getName());
        }

        ServiceType serviceType = ServiceType.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .price(dto.getPrice())
                .build();

        ServiceType saved = serviceTypeRepository.save(serviceType);
        return entityMapper.toServiceTypeDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ServiceTypeDto> getAllServiceTypes() {
        return serviceTypeRepository.findAll().stream()
                .map(entityMapper::toServiceTypeDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ServiceTypeDto getServiceTypeById(Long id) {
        ServiceType serviceType = serviceTypeRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Service type not found with ID: " + id));
        return entityMapper.toServiceTypeDto(serviceType);
    }

    @Transactional
    public ServiceTypeDto updateServiceType(Long id, ServiceTypeDto dto) {
        ServiceType serviceType = serviceTypeRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Service type not found with ID: " + id));

        if (!serviceType.getName().equals(dto.getName()) && serviceTypeRepository.existsByName(dto.getName())) {
            throw new DuplicateEmailException("Service type already exists with name: " + dto.getName());
        }

        serviceType.setName(dto.getName());
        serviceType.setDescription(dto.getDescription());
        serviceType.setPrice(dto.getPrice());

        ServiceType updated = serviceTypeRepository.save(serviceType);
        return entityMapper.toServiceTypeDto(updated);
    }

    @Transactional
    public void deleteServiceType(Long id) {
        ServiceType serviceType = serviceTypeRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Service type not found with ID: " + id));
        serviceTypeRepository.delete(serviceType);
    }
}
