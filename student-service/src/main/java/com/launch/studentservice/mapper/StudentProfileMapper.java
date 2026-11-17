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