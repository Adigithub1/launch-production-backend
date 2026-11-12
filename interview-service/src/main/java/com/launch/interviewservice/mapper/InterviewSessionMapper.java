package com.launch.interviewservice.mapper;

import org.springframework.stereotype.Component;

import com.launch.interviewservice.dto.request.InterviewSessionRequest;
import com.launch.interviewservice.dto.response.InterviewSessionResponse;
import com.launch.interviewservice.entity.InterviewSession;

@Component
public class InterviewSessionMapper {

    public InterviewSession toEntity(
            InterviewSessionRequest request) {

        InterviewSession entity = new InterviewSession();

        entity.setStudentId(request.getStudentId());
        entity.setRoundType(request.getRoundType());
        entity.setStatus(request.getStatus());
        entity.setScore(request.getScore());
        entity.setWeaknesses(request.getWeaknesses());

        /*
         * Defaults required by the merged AI entity.
         * Old CRUD requests don't contain these fields.
         */
        entity.setTargetRole("Career");
        entity.setDifficulty("INTERMEDIATE");
        entity.setLanguage("English");

        return entity;
    }

    public void update(
            InterviewSession entity,
            InterviewSessionRequest request) {

        entity.setStudentId(request.getStudentId());
        entity.setRoundType(request.getRoundType());
        entity.setStatus(request.getStatus());
        entity.setScore(request.getScore());
        entity.setWeaknesses(request.getWeaknesses());
    }

    public InterviewSessionResponse toResponse(
            InterviewSession entity) {

        InterviewSessionResponse response =
                new InterviewSessionResponse();

        response.setId(
                entity.getId() == null
                        ? null
                        : String.valueOf(entity.getId())
        );

        response.setStudentId(entity.getStudentId());
        response.setRoundType(entity.getRoundType());
        response.setStatus(entity.getStatus());
        response.setScore(entity.getScore());
        response.setWeaknesses(entity.getWeaknesses());

        return response;
    }
}