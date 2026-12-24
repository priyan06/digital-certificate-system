package com.college.certsystem.repository;

import com.college.certsystem.entity.AdminConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdminConfigurationRepository extends JpaRepository<AdminConfiguration, Long> {
    Optional<AdminConfiguration> findByConfigKey(String configKey);
}
