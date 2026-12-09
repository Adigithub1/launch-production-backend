package com.launch.roadmapservice.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.launch.roadmapservice.dto.request.GenerateRoadmapRequest;
import com.launch.roadmapservice.dto.request.RoadmapRequest;
import com.launch.roadmapservice.dto.response.RoadmapResponse;
import com.launch.roadmapservice.entity.Roadmap;
import com.launch.roadmapservice.entity.RoadmapPhase;
import com.launch.roadmapservice.exception.ResourceNotFoundException;
import com.launch.roadmapservice.mapper.RoadmapMapper;
import com.launch.roadmapservice.repository.RoadmapPhaseRepository;
import com.launch.roadmapservice.repository.RoadmapRepository;
import com.launch.roadmapservice.service.PersonalizedRoadmapPlanner;
import com.launch.roadmapservice.service.PersonalizedRoadmapPlanner.PhasePlan;
import com.launch.roadmapservice.service.PersonalizedRoadmapPlanner.Plan;
import com.launch.roadmapservice.service.RoadmapService;

@Service
@Transactional
public class RoadmapServiceImpl implements RoadmapService {

    private static final List<String> SUPPORTED_FULL_STACKS = List.of("java", "node", "python");

    private final RoadmapRepository repo;
    private final RoadmapPhaseRepository phaseRepo;
    private final RoadmapMapper mapper;
    private final PersonalizedRoadmapPlanner planner;

    public RoadmapServiceImpl(
            RoadmapRepository repo,
            RoadmapPhaseRepository phaseRepo,
            RoadmapMapper mapper,
            PersonalizedRoadmapPlanner planner) {
        this.repo = repo;
        this.phaseRepo = phaseRepo;
        this.mapper = mapper;
        this.planner = planner;
    }

    @Override
    public RoadmapResponse create(RoadmapRequest request) {
        Roadmap roadmap = repo.save(mapper.toEntity(request));
        return response(roadmap);
    }

    @Override
    @Transactional(readOnly = true)
    public RoadmapResponse get(Long id) {
        return response(repo.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("Roadmap not found with id: " + id)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoadmapResponse> list() {
        return repo.findAll().stream().map(this::response).toList();
    }

    @Override
    public RoadmapResponse update(Long id, RoadmapRequest request) {
        Roadmap roadmap = repo.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("Roadmap not found with id: " + id));
        mapper.update(roadmap, request);
        return response(repo.save(roadmap));
    }

    @Override
    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("Roadmap not found with id: " + id);
        }
        phaseRepo.deleteByRoadmapId(id);
        repo.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public RoadmapResponse getByStudent(Long studentId) {
        return response(repo.findByStudentId(studentId).orElseThrow(() ->
                new ResourceNotFoundException("Roadmap not found for studentId: " + studentId)));
    }

    @Override
    public RoadmapResponse generate(Long studentId, GenerateRoadmapRequest request) {
        validateGenerateRequest(studentId, request);
        Plan plan = planner.plan(request);

        Roadmap roadmap = repo.findByStudentId(studentId).orElseGet(() -> createNewRoadmap(studentId));
        roadmap.setRoadmapKey(plan.roadmapKey());
        roadmap.setTargetRole(plan.targetRole());
        roadmap.setStack(safeStack(request));
        roadmap.setLabel(buildLabel(request));
        roadmap.setStatus("ACTIVE");
        roadmap.setCurrentSkills(plan.currentSkills());
        roadmap.setMissingSkills(plan.missingSkills());
        roadmap.setProjects(plan.projects());
        roadmap.setVersion(roadmap.getVersion() == null ? 1L : roadmap.getVersion() + 1L);
        roadmap = repo.save(roadmap);

        mergeAndSavePhases(roadmap.getId(), plan.phases());
        return response(roadmap);
    }

    @Override
    public RoadmapResponse activate(Long id) {
        Roadmap roadmap = repo.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("Roadmap not found with id: " + id));
        roadmap.setStatus("ACTIVE");
        return response(repo.save(roadmap));
    }

    private RoadmapResponse response(Roadmap roadmap) {
        return mapper.toResponse(roadmap, phaseRepo.findByRoadmapIdOrderByPhaseNumber(roadmap.getId()));
    }

    private Roadmap createNewRoadmap(Long studentId) {
        Roadmap roadmap = new Roadmap();
        roadmap.setStudentId(studentId);
        roadmap.setVersion(0L);
        roadmap.setStatus("ACTIVE");
        return roadmap;
    }

    private void mergeAndSavePhases(Long roadmapId, List<PhasePlan> phasePlans) {
        List<RoadmapPhase> existing = phaseRepo.findByRoadmapIdOrderByPhaseNumber(roadmapId);
        Set<Long> reusedIds = new HashSet<>();
        List<RoadmapPhase> next = new ArrayList<>();

        for (PhasePlan phasePlan : phasePlans) {
            RoadmapPhase phase = createPhase(roadmapId, phasePlan);
            RoadmapPhase compatible = bestCompatible(existing, reusedIds, phase);
            if (compatible != null) {
                phase.setId(compatible.getId());
                phase.setProgress(safeProgress(compatible.getProgress()));
                phase.setStatus(statusFor(compatible.getStatus(), phase.getProgress(), phasePlan.phaseNumber()));
                reusedIds.add(compatible.getId());
            }
            next.add(phase);
        }

        List<RoadmapPhase> obsolete = existing.stream()
                .filter(phase -> phase.getId() != null && !reusedIds.contains(phase.getId()))
                .toList();
        if (!obsolete.isEmpty()) {
            phaseRepo.deleteAll(obsolete);
            phaseRepo.flush();
        }
        phaseRepo.saveAll(next);
        phaseRepo.flush();
    }

    private RoadmapPhase bestCompatible(List<RoadmapPhase> existing, Set<Long> used, RoadmapPhase candidate) {
        RoadmapPhase best = null;
        double bestScore = 0.0;
        for (RoadmapPhase old : existing) {
            if (old.getId() == null || used.contains(old.getId())) {
                continue;
            }
            double score = similarity(old.getSkills(), candidate.getSkills());
            boolean sameTitle = normalize(old.getTitle()).equals(normalize(candidate.getTitle()));
            boolean samePosition = old.getPhaseNumber() != null
                    && old.getPhaseNumber().equals(candidate.getPhaseNumber());
            if ((sameTitle || samePosition) && score >= 0.60 && score > bestScore) {
                best = old;
                bestScore = score;
            }
        }
        return best;
    }

    private double similarity(List<String> left, List<String> right) {
        Set<String> a = normalizedSet(left);
        Set<String> b = normalizedSet(right);
        if (a.isEmpty() && b.isEmpty()) {
            return 1.0;
        }
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }

    private Set<String> normalizedSet(List<String> values) {
        Set<String> normalized = new LinkedHashSet<>();
        if (values != null) {
            values.stream().map(this::normalize).filter(value -> !value.isBlank()).forEach(normalized::add);
        }
        return normalized;
    }

    private RoadmapPhase createPhase(Long roadmapId, PhasePlan plan) {
        RoadmapPhase phase = new RoadmapPhase();
        phase.setRoadmapId(roadmapId);
        phase.setPhaseNumber(plan.phaseNumber());
        phase.setTitle(plan.title());
        phase.setStatus(plan.phaseNumber() == 1 ? "IN_PROGRESS" : "PLANNED");
        phase.setProgress(0);
        phase.setSkills(new ArrayList<>(plan.skills()));
        return phase;
    }

    private String statusFor(String previous, int progress, int phaseNumber) {
        if (progress >= 100) {
            return "COMPLETED";
        }
        if (progress > 0 || "IN_PROGRESS".equalsIgnoreCase(previous)) {
            return "IN_PROGRESS";
        }
        return phaseNumber == 1 ? "IN_PROGRESS" : "PLANNED";
    }

    private int safeProgress(Integer value) {
        return value == null ? 0 : Math.max(0, Math.min(100, value));
    }

    private void validateGenerateRequest(Long studentId, GenerateRoadmapRequest request) {
        if (studentId == null) {
            throw new IllegalArgumentException("studentId is required");
        }
        if (request == null) {
            throw new IllegalArgumentException("GenerateRoadmapRequest is required");
        }
        String targetRole = firstNonBlank(request.getTargetRole(), request.getLearningGoal());
        if (targetRole.isBlank()) {
            throw new IllegalArgumentException("targetRole is required");
        }
        request.setTargetRole(targetRole);

        if (requiresFullStackChoice(targetRole)) {
            String stack = safeStack(request);
            if (stack.isBlank()) {
                throw new IllegalArgumentException("Technology stack is required for " + targetRole);
            }
            if (!SUPPORTED_FULL_STACKS.contains(stack)) {
                throw new IllegalArgumentException("Unsupported technology stack: " + stack
                        + ". Supported values: " + String.join(", ", SUPPORTED_FULL_STACKS));
            }
        }
    }

    private boolean requiresFullStackChoice(String targetRole) {
        String role = normalize(targetRole);
        return role.equals("fullstackengineer") || role.equals("fullstackdeveloper");
    }

    private String buildLabel(GenerateRoadmapRequest request) {
        LinkedHashSet<String> parts = new LinkedHashSet<>();
        addIfPresent(parts, request.getEducationLevel());
        addIfPresent(parts, firstNonBlank(request.getDiscipline(), request.getFaculty()));
        addIfPresent(parts, request.getDegree());
        addIfPresent(parts, firstNonBlank(request.getBranch(), request.getSpecialization(), request.getFocus()));
        return parts.isEmpty() ? "Career Roadmap" : String.join(" · ", parts);
    }

    private void addIfPresent(Set<String> values, String value) {
        if (value != null && !value.isBlank()) {
            values.add(value.trim());
        }
    }

    private String safeStack(GenerateRoadmapRequest request) {
        return request == null || request.getStack() == null
                ? ""
                : request.getStack().trim().toLowerCase(Locale.ROOT);
    }

    private String firstNonBlank(String... values) {
        if (values != null) {
            for (String value : values) {
                if (value != null && !value.isBlank()) {
                    return value.trim();
                }
            }
        }
        return "";
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
    }
}
