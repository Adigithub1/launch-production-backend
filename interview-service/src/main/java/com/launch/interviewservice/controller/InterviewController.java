package com.launch.interviewservice.controller;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.launch.interviewservice.dto.request.AnswerRequest;
import com.launch.interviewservice.dto.request.StartInterviewRequest;
import com.launch.interviewservice.dto.response.InterviewResponse;
import com.launch.interviewservice.service.InterviewService;

@RestController
@RequestMapping("/api/interviews")
@CrossOrigin(origins = { "http://localhost:5173", "https://your-launch-domain.example" })
public class InterviewController {
	private final InterviewService service;

	public InterviewController(InterviewService service) {
		this.service = service;
	}

	@PostMapping("/start")
	public InterviewResponse start(@RequestBody StartInterviewRequest r) {
		return service.start(r);
	}

	@PostMapping("/{id}/answer")
	public InterviewResponse answer(@PathVariable Long id, @RequestBody AnswerRequest r) {
		return service.answer(id, r);
	}

	@PostMapping("/{id}/complete")
	public InterviewResponse complete(@PathVariable Long id) {
		return service.complete(id);
	}

	@GetMapping("/{id}")
	public InterviewResponse get(@PathVariable Long id) {
		return service.get(id);
	}

	@GetMapping("/students/{studentId}")
	public List<InterviewResponse> history(@PathVariable Long studentId) {
		return service.history(studentId);
	}
}
