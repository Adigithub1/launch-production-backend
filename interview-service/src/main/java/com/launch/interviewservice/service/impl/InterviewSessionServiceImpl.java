package com.launch.interviewservice.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.launch.interviewservice.dto.request.InterviewSessionRequest;
import com.launch.interviewservice.dto.response.InterviewSessionResponse;
import com.launch.interviewservice.exception.ResourceNotFoundException;
import com.launch.interviewservice.mapper.InterviewSessionMapper;
import com.launch.interviewservice.repository.InterviewSessionRepository;
import com.launch.interviewservice.service.InterviewSessionService;

@Service
@Transactional
public class InterviewSessionServiceImpl
        implements InterviewSessionService {

    private final InterviewSessionRepository repo;
    private final InterviewSessionMapper mapper;

    public InterviewSessionServiceImpl(
            InterviewSessionRepository repo,
            InterviewSessionMapper mapper) {

        this.repo = repo;
        this.mapper = mapper;
    }

    @Override
    public InterviewSessionResponse create(
            InterviewSessionRequest request) {

        return mapper.toResponse(
                repo.save(
                        mapper.toEntity(request)
                )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public InterviewSessionResponse get(Long id) {

        return mapper.toResponse(
                repo.findById(id)
                        .orElseThrow(
                                () -> new ResourceNotFoundException(
                                        "InterviewSession not found: "
                                                + id
                                )
                        )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewSessionResponse> list() {

        return repo.findAll()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Override
    public InterviewSessionResponse update(
            Long id,
            InterviewSessionRequest request) {

        var entity = repo.findById(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "InterviewSession not found: "
                                        + id
                        )
                );

        mapper.update(entity, request);

        return mapper.toResponse(
                repo.save(entity)
        );
    }

    @Override
    public void delete(Long id) {

        var entity = repo.findById(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "InterviewSession not found: "
                                        + id
                        )
                );

        repo.delete(entity);
    }
}