package com.dmart.support_intake.service;

import com.dmart.support_intake.dto.EventRequest;
import com.dmart.support_intake.entity.SignatureRegistry;
import com.dmart.support_intake.repository.SignatureRegistryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class ClassificationService {

    private static final Logger log = LoggerFactory.getLogger(ClassificationService.class);
    private final SignatureRegistryRepository registryRepository;

    public ClassificationService(SignatureRegistryRepository registryRepository) {
        this.registryRepository = registryRepository;
    }

    public String classify(EventRequest request) {
        String projectCode = request.getProjectCode() != null ? request.getProjectCode().trim() : "DEFAULT";
        String integrationName = request.getIntegrationName() != null ? request.getIntegrationName().trim() : "";
        String errorCode = request.getErrorCode() != null ? request.getErrorCode().trim() : "";

        if (!integrationName.isEmpty()) {
            Optional<SignatureRegistry> match = registryRepository.findByProjectCodeAndPatternNameIgnoreCase(projectCode, integrationName);
            if (match.isPresent()) {
                return match.get().getCategory();
            }
        }

        if (!errorCode.isEmpty()) {
            Optional<SignatureRegistry> match = registryRepository.findByProjectCodeAndPatternNameIgnoreCase(projectCode, errorCode);
            if (match.isPresent()) {
                return match.get().getCategory();
            }
        }

        log.warn("Unregistered signature for Project: '{}', Integration: '{}'", projectCode, integrationName);
        return null;
    }
}