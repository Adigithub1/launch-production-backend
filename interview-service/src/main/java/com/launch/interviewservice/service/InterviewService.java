package com.launch.interviewservice.service;

import com.launch.interviewservice.game.GameEvents;
import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.launch.interviewservice.dto.request.AnswerRequest;
import com.launch.interviewservice.dto.request.StartInterviewRequest;
import com.launch.interviewservice.dto.response.InterviewResponse;
import com.launch.interviewservice.entity.InterviewSession;
import com.launch.interviewservice.repository.InterviewSessionRepository;

@Service
@Transactional
public class InterviewService {
    private static final Pattern SCORE_PATTERN =
        Pattern.compile("(?i)SCORE\\s*:\\s*(\\d{1,3})");

    private final InterviewSessionRepository repository;
    private final GeminiInterviewAIService ai;

    public InterviewService(InterviewSessionRepository repository,
                            GeminiInterviewAIService ai) {
        this.repository = repository;
        this.ai = ai;
    }

    public InterviewResponse start(StartInterviewRequest request) {
        if (request.studentId() == null) {
            throw new IllegalArgumentException("studentId is required");
        }

        String role = required(request.targetRole(), "targetRole");
        String type = value(request.interviewType(), "DOMAIN").toUpperCase();
        String difficulty = value(request.difficulty(), "INTERMEDIATE").toUpperCase();
        String language = value(request.language(), "English");
        int maximumQuestions = request.maximumQuestions() == null
            ? 5
            : Math.max(3, Math.min(10, request.maximumQuestions()));

        String projectContext = projectContext(request.projectTitle(), request.projectEvidenceSummary());
        String firstQuestion = ai.firstQuestion(role, type, difficulty, language, projectContext);

        InterviewSession session = new InterviewSession();
        session.setStudentId(request.studentId());
        session.setRoadmapKey(request.roadmapKey());
        session.setProjectId(request.projectId());
        session.setProjectTitle(clean(request.projectTitle(), 300));
        session.setProjectEvidenceSummary(clean(request.projectEvidenceSummary(), 4000));
        session.setTargetRole(role);
        session.setInterviewType(type);
        session.setDifficulty(difficulty);
        session.setLanguage(language);
        session.setStatus("IN_PROGRESS");
        session.setCurrentQuestionNumber(1);
        session.setMaximumQuestions(maximumQuestions);
        session.setCurrentQuestion(firstQuestion);
        session.setTranscript("Q1: " + firstQuestion);
        session.setStartedAt(Instant.now());

        return response(repository.save(session));
    }

    public InterviewResponse answer(Long id, AnswerRequest request) {
        InterviewSession session = getEntity(id);
        if (!"IN_PROGRESS".equals(session.getStatus())) {
            throw new IllegalStateException("Interview is not active");
        }

        String answer = required(request.answer(), "answer");
        String transcript = session.getTranscript()
            + "\nA" + session.getCurrentQuestionNumber() + ": " + answer;

        if (session.getCurrentQuestionNumber() >= session.getMaximumQuestions()) {
            session.setTranscript(transcript);
            return completeEntity(session);
        }

        int nextNumber = session.getCurrentQuestionNumber() + 1;
        String nextQuestion = ai.followUp(
            session.getTargetRole(),
            session.getInterviewType(),
            session.getCurrentQuestion(),
            answer,
            nextNumber,
            projectContext(session.getProjectTitle(), session.getProjectEvidenceSummary())
        );

        session.setCurrentQuestionNumber(nextNumber);
        session.setCurrentQuestion(nextQuestion);
        session.setTranscript(transcript + "\nQ" + nextNumber + ": " + nextQuestion);

        return response(repository.save(session));
    }

    public InterviewResponse complete(Long id) {
        return completeEntity(getEntity(id));
    }

    @Transactional(readOnly = true)
    public InterviewResponse get(Long id) {
        return response(getEntity(id));
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> history(Long studentId) {
        return repository.findByStudentIdOrderByStartedAtDesc(studentId)
            .stream().map(this::response).toList();
    }

    private InterviewResponse completeEntity(InterviewSession session) {
        String feedback = ai.evaluate(session.getTargetRole(), session.getTranscript(),
                projectContext(session.getProjectTitle(), session.getProjectEvidenceSummary()));
        session.setFinalFeedback(feedback);
        session.setOverallScore(parseScore(feedback));
        boolean firstCompletion = !"COMPLETED".equals(session.getStatus());
        session.setStatus("COMPLETED");
        session.setCompletedAt(Instant.now());
        InterviewSession saved = repository.save(session);
        if (firstCompletion && answeredEnough(saved)) {
            GameEvents.send("INTERVIEW_COMPLETED", saved.getStudentId(), String.valueOf(saved.getId()), saved.getRoundType());
        }
        return response(saved);
    }

    /** XP only when the student really took part: at least min(3, number of questions) answers in the transcript. */
    private boolean answeredEnough(InterviewSession s) {
        String t = s.getTranscript();
        if (t == null) return false;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?m)^A\\d+:").matcher(t);
        int answers = 0;
        while (m.find()) answers++;
        int max = s.getMaximumQuestions() == null ? 5 : s.getMaximumQuestions();
        return answers >= Math.max(1, Math.min(3, max));
    }

    private int parseScore(String text) {
        var matcher = SCORE_PATTERN.matcher(text == null ? "" : text);
        return matcher.find()
            ? Math.max(0, Math.min(100, Integer.parseInt(matcher.group(1))))
            : 0;
    }

    private InterviewSession getEntity(Long id) {
        return repository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Interview not found: " + id));
    }

    private String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value.trim();
    }

    private String value(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private String projectContext(String title, String evidence) {
        if ((title == null || title.isBlank()) && (evidence == null || evidence.isBlank())) return "";
        return "Project: " + value(title, "Student project") + ". Evidence: " + value(evidence, "No evidence summary supplied.");
    }

    private String clean(String value, int maximum) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.length() <= maximum ? trimmed : trimmed.substring(0, maximum);
    }

    private InterviewResponse response(InterviewSession session) {
        return new InterviewResponse(
            session.getId(),
            session.getStatus(),
            session.getCurrentQuestionNumber(),
            session.getMaximumQuestions(),
            session.getCurrentQuestion(),
            session.getOverallScore(),
            session.getFinalFeedback(),
            session.getInterviewType(),
            session.getDifficulty(),
            session.getProjectTitle(),
            session.getStartedAt()
        );
    }
}
