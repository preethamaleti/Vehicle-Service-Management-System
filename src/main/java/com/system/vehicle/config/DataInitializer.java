package com.system.vehicle.config;

import com.system.vehicle.entity.*;
import com.system.vehicle.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final MechanicRepository mechanicRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final ServiceCenterRepository serviceCenterRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            MechanicRepository mechanicRepository,
            ServiceTypeRepository serviceTypeRepository,
            ServiceCenterRepository serviceCenterRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.mechanicRepository = mechanicRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.serviceCenterRepository = serviceCenterRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        // Only initialize if no users exist in the database
        if (userRepository.count() == 0) {
            System.out.println("Initializing default database records...");

            // 1. Create Default Admin User
            User admin = User.builder()
                    .name("System Admin")
                    .email("admin@care.com")
                    .password(passwordEncoder.encode("admin123"))
                    .role(Role.ADMIN)
                    .build();
            userRepository.save(admin);
            System.out.println("Created Admin User: admin@care.com / admin123");

            // 2. Create Default Mechanic User & Profile
            User mechanicUser = User.builder()
                    .name("Mike Mechanic")
                    .email("mechanic@care.com")
                    .password(passwordEncoder.encode("mech123"))
                    .role(Role.MECHANIC)
                    .build();

            Mechanic mechanic = Mechanic.builder()
                    .user(mechanicUser)
                    .specialization("Engine Repair & Tuning")
                    .experience(8)
                    .build();
            mechanicRepository.save(mechanic);
            System.out.println("Created Mechanic Profile: mechanic@care.com / mech123");

            // 3. Create Default Service Packages
            ServiceType oilChange = ServiceType.builder()
                    .name("Standard Oil Service")
                    .description("Full engine oil replacement, oil filter check, and fluid level top-up.")
                    .price(80.00)
                    .build();
            serviceTypeRepository.save(oilChange);

            ServiceType brakeRepair = ServiceType.builder()
                    .name("Full Brake Refurbish")
                    .description("Replace brake pads, resurface rotors, inspect calipers, and road test.")
                    .price(150.00)
                    .build();
            serviceTypeRepository.save(brakeRepair);
            System.out.println("Created Default Service Packages: Oil Change, Brake Refurbish");

            // 4. Create Default Service Center
            ServiceCenter downtownCenter = ServiceCenter.builder()
                    .name("Downtown Service Center")
                    .address("456 Main St, Downtown Hub")
                    .phone("011-222-3333")
                    .build();
            serviceCenterRepository.save(downtownCenter);
            System.out.println("Created Default Service Center: Downtown branch");
            System.out.println("Database initialization completed successfully!");
        }
    }
}
