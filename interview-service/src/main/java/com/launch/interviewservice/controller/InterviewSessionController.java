package com.launch.interviewservice.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.launch.interviewservice.dto.request.InterviewSessionRequest;
import com.launch.interviewservice.dto.response.InterviewSessionResponse;
import com.launch.interviewservice.service.InterviewSessionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/interview")
public class InterviewSessionController {

    private final InterviewSessionService service;

    public InterviewSessionController(
            InterviewSessionService service) {

        this.service = service;
    }

    @PostMapping
    public ResponseEntity<InterviewSessionResponse> create(
            @Valid @RequestBody InterviewSessionRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.create(request));
    }

    @GetMapping("/{id}")
    public InterviewSessionResponse get(
            @PathVariable Long id) {

        return service.get(id);
    }

    @GetMapping
    public List<InterviewSessionResponse> list() {

        return service.list();
    }

    @PutMapping("/{id}")
    public InterviewSessionResponse update(
            @PathVariable Long id,
            @Valid @RequestBody InterviewSessionRequest request) {

        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long id) {

        service.delete(id);
    }
}