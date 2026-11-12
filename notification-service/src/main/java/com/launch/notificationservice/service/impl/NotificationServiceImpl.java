package com.launch.notificationservice.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.launch.notificationservice.dto.request.NotificationRequest;
import com.launch.notificationservice.dto.response.NotificationResponse;
import com.launch.notificationservice.entity.Notification;
import com.launch.notificationservice.exception.ResourceNotFoundException;
import com.launch.notificationservice.mapper.NotificationMapper;
import com.launch.notificationservice.repository.NotificationRepository;
import com.launch.notificationservice.service.NotificationService;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository repo;
    private final NotificationMapper mapper;

    public NotificationServiceImpl(
            NotificationRepository repo,
            NotificationMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }

    @Override
    public NotificationResponse create(NotificationRequest r) {
        return mapper.toResponse(
                repo.save(mapper.toEntity(r))
        );
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationResponse get(Long id) {
        return mapper.toResponse(
                repo.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Notification not found with id: " + id
                                )
                        )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> list() {
        return repo.findAll()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Override
    public NotificationResponse update(
            Long id,
            NotificationRequest r) {

        Notification e = repo.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Notification not found with id: " + id
                        )
                );

        mapper.update(e, r);

        return mapper.toResponse(repo.save(e));
    }

    @Override
    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException(
                    "Notification not found with id: " + id
            );
        }

        repo.deleteById(id);
    }
}