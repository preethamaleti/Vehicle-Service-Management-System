package com.system.vehicle.service;

import com.system.vehicle.dto.MechanicRequestDto;
import com.system.vehicle.dto.MechanicResponseDto;
import com.system.vehicle.dto.MechanicUpdateDto;
import com.system.vehicle.entity.Mechanic;
import com.system.vehicle.entity.Role;
import com.system.vehicle.entity.User;
import com.system.vehicle.exception.DuplicateEmailException;
import com.system.vehicle.exception.UserNotFoundException;
import com.system.vehicle.mapper.EntityMapper;
import com.system.vehicle.repository.MechanicRepository;
import com.system.vehicle.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MechanicService {

    private final MechanicRepository mechanicRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityMapper entityMapper;

    public MechanicService(
            MechanicRepository mechanicRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            EntityMapper entityMapper) {
        this.mechanicRepository = mechanicRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.entityMapper = entityMapper;
    }

    @Transactional
    public MechanicResponseDto createMechanic(MechanicRequestDto dto) {
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new DuplicateEmailException("Email address is already in use: " + dto.getEmail());
        }

        User user = User.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .role(Role.MECHANIC)
                .build();

        Mechanic mechanic = Mechanic.builder()
                .user(user)
                .specialization(dto.getSpecialization())
                .experience(dto.getExperience())
                .build();

        Mechanic savedMechanic = mechanicRepository.save(mechanic);
        return entityMapper.toMechanicResponse(savedMechanic);
    }

    @Transactional(readOnly = true)
    public Page<MechanicResponseDto> getAllMechanics(Pageable pageable) {
        return mechanicRepository.findAll(pageable).map(entityMapper::toMechanicResponse);
    }

    @Transactional(readOnly = true)
    public MechanicResponseDto getMechanicById(Long id) {
        Mechanic mechanic = mechanicRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Mechanic not found with ID: " + id));
        return entityMapper.toMechanicResponse(mechanic);
    }

    @Transactional
    public MechanicResponseDto updateMechanic(Long id, MechanicUpdateDto dto) {
        Mechanic mechanic = mechanicRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Mechanic not found with ID: " + id));

        User user = mechanic.getUser();
        user.setName(dto.getName());
        mechanic.setSpecialization(dto.getSpecialization());
        mechanic.setExperience(dto.getExperience());

        Mechanic updatedMechanic = mechanicRepository.save(mechanic);
        return entityMapper.toMechanicResponse(updatedMechanic);
    }

    @Transactional
    public void deleteMechanic(Long id) {
        Mechanic mechanic = mechanicRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Mechanic not found with ID: " + id));
        mechanicRepository.delete(mechanic);
    }
}
