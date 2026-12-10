package com.launch.studentservice.mapper;

import org.springframework.stereotype.Component;

import com.launch.studentservice.dto.request.StudentProfileRequest;
import com.launch.studentservice.dto.response.StudentProfileResponse;
import com.launch.studentservice.entity.StudentProfile;

@Component
public class StudentProfileMapper {

    public StudentProfile toEntity(StudentProfileRequest request) {

        StudentProfile entity = new StudentProfile();

        entity.setUserId(request.getUserId());
        entity.setName(request.getName());
        entity.setEmail(request.getEmail());
        entity.setPhone(request.getPhone());
        entity.setStream(request.getStream());
        entity.setBranch(request.getBranch());
        entity.setSpecialization(request.getSpecialization());

        entity.setTargetRole(request.getTargetRole());
        entity.setStack(request.getStack());
        entity.setDesignation(request.getDesignation());

        entity.setCollege(request.getCollege());
        entity.setGraduationYear(request.getGraduationYear());
        entity.setSkills(request.getSkills());
        entity.setInterests(request.getInterests());
        entity.setResumeKey(request.getResumeKey());
        entity.setDeviceAccess(deviceAccess(request.getDeviceAccess()));

        return entity;
    }

    public void update(
            StudentProfile entity,
            StudentProfileRequest request) {

        entity.setName(request.getName());
        entity.setEmail(request.getEmail());
        entity.setPhone(request.getPhone());
        entity.setStream(request.getStream());
        entity.setBranch(request.getBranch());
        entity.setSpecialization(request.getSpecialization());

        entity.setTargetRole(request.getTargetRole());
        entity.setStack(request.getStack());
        entity.setDesignation(request.getDesignation());

        entity.setCollege(request.getCollege());
        entity.setGraduationYear(request.getGraduationYear());
        entity.setSkills(request.getSkills());
        entity.setInterests(request.getInterests());
        entity.setResumeKey(request.getResumeKey());

        // Only overwrite when the client sends it, so older profile screens do not clear it.
        if (request.getDeviceAccess() != null) {
            entity.setDeviceAccess(deviceAccess(request.getDeviceAccess()));
        }
    }

    private static final java.util.Set<String> DEVICE_ACCESS =
            java.util.Set.of("LAPTOP", "MOBILE_ONLY", "SHARED_COMPUTER", "OFFLINE");

    private String deviceAccess(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(java.util.Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (!DEVICE_ACCESS.contains(normalized)) {
            throw new IllegalArgumentException(
                    "deviceAccess must be one of LAPTOP, MOBILE_ONLY, SHARED_COMPUTER, OFFLINE");
        }
        return normalized;
    }

    public StudentProfileResponse toResponse(StudentProfile entity) {

        StudentProfileResponse response = new StudentProfileResponse();

        response.setId(entity.getId());
        response.setUserId(entity.getUserId());
        response.setName(entity.getName());
        response.setEmail(entity.getEmail());
        response.setPhone(entity.getPhone());
        response.setStream(entity.getStream());
        response.setBranch(entity.getBranch());
        response.setSpecialization(entity.getSpecialization());

        response.setTargetRole(entity.getTargetRole());
        response.setStack(entity.getStack());
        response.setDesignation(entity.getDesignation());

        response.setCollege(entity.getCollege());
        response.setGraduationYear(entity.getGraduationYear());
        response.setSkills(entity.getSkills());
        response.setInterests(entity.getInterests());
        response.setResumeKey(entity.getResumeKey());
        response.setDeviceAccess(entity.getDeviceAccess());

        response.setProfileCompletion(
                calculateProfileCompletion(entity)
        );

        response.setCreatedAt(entity.getCreatedAt());
        response.setUpdatedAt(entity.getUpdatedAt());

        return response;
    }

    private int calculateProfileCompletion(StudentProfile p) {

        int total = 11;
        int completed = 0;

        if (hasValue(p.getName())) {
            completed++;
        }

        if (hasValue(p.getEmail())) {
            completed++;
        }

        if (hasValue(p.getPhone())) {
            completed++;
        }

        if (hasValue(p.getStream())) {
            completed++;
        }

        if (hasValue(p.getCollege())) {
            completed++;
        }

        if (hasValue(p.getGraduationYear())) {
            completed++;
        }

        if (hasValue(p.getTargetRole())) {
            completed++;
        }

        if (hasValue(p.getDesignation())) {
            completed++;
        }

        if (hasValue(p.getSkills())) {
            completed++;
        }

        if (hasValue(p.getInterests())) {
            completed++;
        }

        if (hasValue(p.getResumeKey())) {
            completed++;
        }

        return Math.round(
                completed * 100f / total
        );
    }

    private boolean hasValue(String value) {
        return value != null
                && !value.trim().isEmpty();
    }
}