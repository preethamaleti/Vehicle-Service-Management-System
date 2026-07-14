package com.system.vehicle.service;

import com.system.vehicle.dto.CustomerResponseDto;
import com.system.vehicle.dto.CustomerUpdateRequestDto;
import com.system.vehicle.entity.Customer;
import com.system.vehicle.entity.Role;
import com.system.vehicle.entity.User;
import com.system.vehicle.exception.DuplicateEmailException;
import com.system.vehicle.exception.UnauthorizedAccessException;
import com.system.vehicle.exception.UserNotFoundException;
import com.system.vehicle.mapper.EntityMapper;
import com.system.vehicle.repository.CustomerRepository;
import com.system.vehicle.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final EntityMapper entityMapper;

    public CustomerService(CustomerRepository customerRepository, UserRepository userRepository, EntityMapper entityMapper) {
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.entityMapper = entityMapper;
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponseDto> getAllCustomers(Pageable pageable) {
        return customerRepository.findAll(pageable).map(entityMapper::toCustomerResponse);
    }

    @Transactional(readOnly = true)
    public CustomerResponseDto getCustomerById(Long id, String authenticatedEmail, boolean isAdmin) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Customer profile not found with ID: " + id));

        if (!isAdmin && !customer.getUser().getEmail().equals(authenticatedEmail)) {
            throw new UnauthorizedAccessException("You are not authorized to view this customer profile");
        }

        return entityMapper.toCustomerResponse(customer);
    }

    @Transactional(readOnly = true)
    public Customer getCustomerEntityByEmail(String email) {
        return customerRepository.findByUserEmail(email)
                .orElseThrow(() -> new UserNotFoundException("Customer profile not found for email: " + email));
    }

    @Transactional
    public CustomerResponseDto updateCustomer(Long id, CustomerUpdateRequestDto dto, String authenticatedEmail, boolean isAdmin) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Customer profile not found with ID: " + id));

        if (!isAdmin && !customer.getUser().getEmail().equals(authenticatedEmail)) {
            throw new UnauthorizedAccessException("You are not authorized to update this customer profile");
        }

        User user = customer.getUser();
        user.setName(dto.getName());
        customer.setPhone(dto.getPhone());
        customer.setAddress(dto.getAddress());

        Customer updatedCustomer = customerRepository.save(customer);
        return entityMapper.toCustomerResponse(updatedCustomer);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Customer profile not found with ID: " + id));
        customerRepository.delete(customer);
    }
}
