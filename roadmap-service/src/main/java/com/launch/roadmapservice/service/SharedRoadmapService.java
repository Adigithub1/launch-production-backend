package com.launch.roadmapservice.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.Edge;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.Metric;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.NextAction;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.Node;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.Phase;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.PreferenceResponse;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.Progress;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.RoadmapResponse;
import com.launch.roadmapservice.dto.response.SharedRoadmapDtos.Target;
import com.launch.roadmapservice.entity.GraphRoadmap;
import com.launch.roadmapservice.entity.GraphRoadmapEdge;
import com.launch.roadmapservice.entity.GraphRoadmapNode;
import com.launch.roadmapservice.entity.StudentRoadmapPreference;
import com.launch.roadmapservice.exception.ResourceNotFoundException;
import com.launch.roadmapservice.repository.GraphRoadmapEdgeRepository;
import com.launch.roadmapservice.repository.GraphRoadmapNodeRepository;
import com.launch.roadmapservice.repository.GraphRoadmapRepository;
import com.launch.roadmapservice.repository.StudentRoadmapPreferenceRepository;
import com.launch.roadmapservice.service.LearningProgressReader.LearningSnapshot;

@Service
public class SharedRoadmapService {
    private static final Set<String> COMPLETE_STATES = Set.of("COMPLETED", "DONE", "SKIPPED");

    private final GraphRoadmapRepository roadmaps;
    private final GraphRoadmapNodeRepository nodes;
    private final GraphRoadmapEdgeRepository edges;
    private final LearningProgressReader learningProgress;
    private final StudentRoadmapPreferenceRepository preferences;

    public SharedRoadmapService(GraphRoadmapRepository roadmaps, GraphRoadmapNodeRepository nodes,
            GraphRoadmapEdgeRepository edges, LearningProgressReader learningProgress,
            StudentRoadmapPreferenceRepository preferences) {
        this.roadmaps = roadmaps;
        this.nodes = nodes;
        this.edges = edges;
        this.learningProgress = learningProgress;
        this.preferences = preferences;
    }

    @Transactional(readOnly = true)
    public RoadmapResponse get(Long studentId, String requestedRoadmapKey) {
        GraphRoadmap roadmap = findRoadmap(studentId, requestedRoadmapKey);
        List<GraphRoadmapNode> storedNodes = nodes.findByRoadmapIdOrderByDisplayOrder(roadmap.getId());
        List<GraphRoadmapEdge> storedEdges = edges.findByRoadmapId(roadmap.getId());
        Map<String, LearningState> learningByNode = learningProgress
                .forRoadmap(studentId, roadmap.getRoadmapKey()).stream()
                .filter(progress -> progress.nodeKey() != null)
                .collect(Collectors.toMap(
                        LearningSnapshot::nodeKey,
                        progress -> new LearningState(clamp(progress.progress()), upper(progress.status())),
                        this::strongerLearningState,
                        LinkedHashMap::new));

        Map<String, List<String>> prerequisites = new LinkedHashMap<>();
        storedEdges.forEach(edge -> prerequisites
                .computeIfAbsent(edge.getTargetNodeKey(), ignored -> new ArrayList<>())
                .add(edge.getSourceNodeKey()));

        Set<String> completedKeys = storedNodes.stream()
                .filter(node -> isComplete(node.getStatus(), learningByNode.get(node.getNodeKey())))
                .map(GraphRoadmapNode::getNodeKey)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<Node> sharedNodes = new ArrayList<>();
        for (GraphRoadmapNode stored : storedNodes) {
            List<String> required = List.copyOf(prerequisites.getOrDefault(stored.getNodeKey(), List.of()));
            LearningState learning = learningByNode.get(stored.getNodeKey());
            String status = derivedStatus(stored.getStatus(), learning, required, completedKeys);
            // Older generated graphs stored every node as TOPIC. Recover the intended
            // destination from stable node keys and phase names so the shared response can
            // still link to Learning, Projects, Interviews, and Jobs.
            String type = effectiveType(stored.getNodeType(), stored.getNodeKey(), stored.getPhaseTitle());
            sharedNodes.add(new Node(
                    stored.getNodeKey(),
                    type,
                    stored.getTitle(),
                    nonBlank(stored.getDescription(), "Complete this step and use it in the next stage of your roadmap."),
                    status,
                    learning == null ? percentFor(status) : learning.percent(),
                    stored.getDisplayOrder() == null ? sharedNodes.size() + 1 : stored.getDisplayOrder(),
                    required,
                    targetFor(type, stored.getNodeKey())));
        }

        Map<String, List<Node>> phaseNodes = new LinkedHashMap<>();
        Map<String, String> phaseTitles = new LinkedHashMap<>();
        for (int index = 0; index < storedNodes.size(); index++) {
            GraphRoadmapNode stored = storedNodes.get(index);
            String title = nonBlank(stored.getPhaseTitle(), "Core roadmap");
            String key = slug(title);
            phaseTitles.putIfAbsent(key, title);
            phaseNodes.computeIfAbsent(key, ignored -> new ArrayList<>()).add(sharedNodes.get(index));
        }

        List<Phase> phases = new ArrayList<>();
        int phasePosition = 1;
        for (Map.Entry<String, List<Node>> entry : phaseNodes.entrySet()) {
            List<Node> items = List.copyOf(entry.getValue());
            Progress progress = progress(items);
            String title = phaseTitles.get(entry.getKey());
            phases.add(new Phase(entry.getKey(), phasePosition++, title,
                    "Complete the " + title + " outcomes and unlock the next phase.", progress, items));
        }

        Progress overall = progress(sharedNodes);
        List<Metric> metrics = List.of(
                metric("skills", "Skills", "Skill and topic nodes completed", sharedNodes,
                        node -> Set.of("SKILL", "TOPIC").contains(node.type())),
                metric("projects", "Projects", "Roadmap project checkpoints completed", sharedNodes,
                        node -> "PROJECT".equals(node.type())),
                metric("career-checkpoints", "Career checkpoints",
                        "Interview, milestone and job-readiness checkpoints completed", sharedNodes,
                        node -> Set.of("INTERVIEW", "MILESTONE", "JOB", "PLACEMENT").contains(node.type())));

        Node current = sharedNodes.stream()
                .filter(node -> "IN_PROGRESS".equals(node.status()))
                .findFirst()
                .orElseGet(() -> sharedNodes.stream()
                        .filter(node -> "NOT_STARTED".equals(node.status()))
                        .findFirst()
                        .orElse(null));
        NextAction nextAction = current == null ? null
                : new NextAction(current.nodeKey(), current.title(),
                        "Next unlocked step in " + phaseFor(current.nodeKey(), phases), current.target().route());

        List<Edge> responseEdges = storedEdges.stream()
                .sorted(Comparator.comparing(GraphRoadmapEdge::getId))
                .map(edge -> new Edge(edge.getSourceNodeKey(), edge.getTargetNodeKey(), "PREREQUISITE"))
                .toList();

        String preferredView = preferences.findByStudentId(studentId)
                .map(StudentRoadmapPreference::getRoadmapView)
                .filter(value -> Set.of("overview", "map").contains(value))
                .orElse("overview");

        return new RoadmapResponse(roadmap.getId(), studentId, roadmap.getRoadmapKey(), 1,
                roadmap.getTargetRole(), roadmap.getLabel(), overall, metrics, nextAction,
                List.copyOf(phases), responseEdges, preferredView);
    }

    @Transactional
    public PreferenceResponse savePreference(Long studentId, String roadmapView) {
        String view = lower(roadmapView);
        if (!Set.of("overview", "map").contains(view)) {
            throw new IllegalArgumentException("roadmapView must be overview or map.");
        }
        StudentRoadmapPreference preference = preferences.findByStudentId(studentId)
                .orElseGet(StudentRoadmapPreference::new);
        preference.setStudentId(studentId);
        preference.setRoadmapView(view);
        preferences.save(preference);
        return new PreferenceResponse(studentId, view);
    }

    private GraphRoadmap findRoadmap(Long studentId, String requestedRoadmapKey) {
        if (studentId == null) {
            throw new IllegalArgumentException("Student ID is required.");
        }
        if (requestedRoadmapKey != null && !requestedRoadmapKey.isBlank()) {
            return roadmaps.findByStudentIdAndRoadmapKey(studentId, requestedRoadmapKey.trim())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Roadmap graph not found for " + requestedRoadmapKey.trim()));
        }
        return roadmaps.findFirstByStudentIdOrderByIdDesc(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadmap graph not found for student " + studentId));
    }

    private String derivedStatus(String storedStatus, LearningState learning, List<String> prerequisites,
            Set<String> completedKeys) {
        String stored = upper(storedStatus);
        if (isComplete(storedStatus, learning)) {
            return "COMPLETED";
        }
        if (learning != null && (learning.percent() > 0
                || Set.of("IN_PROGRESS", "CURRENT").contains(learning.status()))) {
            return "IN_PROGRESS";
        }
        if (!prerequisites.stream().allMatch(completedKeys::contains)) {
            return "LOCKED";
        }
        if (Set.of("IN_PROGRESS", "CURRENT").contains(stored)) {
            return "IN_PROGRESS";
        }
        return "NOT_STARTED";
    }

    private boolean isComplete(String graphStatus, LearningState learning) {
        return COMPLETE_STATES.contains(upper(graphStatus))
                || learning != null && (learning.percent() >= 100 || COMPLETE_STATES.contains(learning.status()));
    }

    private LearningState strongerLearningState(LearningState left, LearningState right) {
        if (right.percent() > left.percent()) {
            return right;
        }
        if (right.percent() == left.percent() && COMPLETE_STATES.contains(right.status())) {
            return right;
        }
        return left;
    }

    private Target targetFor(String rawType, String nodeKey) {
        String type = upper(rawType);
        String ref = nodeKey;
        String encoded = URLEncoder.encode(ref, StandardCharsets.UTF_8).replace("+", "%20");
        return switch (type) {
            case "PROJECT" -> new Target("PROJECT", ref, "/student/projects?roadmapNode=" + encoded);
            case "INTERVIEW", "MILESTONE" ->
                new Target("INTERVIEW_ROUND", ref, "/student/interviews?round=" + encoded);
            case "JOB", "PLACEMENT" -> new Target("JOBS_FILTER", ref, "/student/jobs?skill=" + encoded);
            default -> new Target("TOPIC", ref, "/student/learning/topics/" + encoded);
        };
    }

    private Metric metric(String key, String label, String definition, List<Node> all, Predicate<Node> filter) {
        List<Node> matching = all.stream().filter(filter).toList();
        int completed = (int) matching.stream().filter(node -> "COMPLETED".equals(node.status())).count();
        return new Metric(key, label, completed, matching.size(), definition);
    }

    private Progress progress(List<Node> values) {
        int total = values.size();
        int completed = (int) values.stream().filter(node -> "COMPLETED".equals(node.status())).count();
        int percent = total == 0 ? 0 : (int) Math.round(completed * 100.0 / total);
        return new Progress(completed, total, percent);
    }

    private int percentFor(String status) {
        return switch (status) {
            case "COMPLETED" -> 100;
            case "IN_PROGRESS" -> 50;
            default -> 0;
        };
    }

    private int clamp(Integer value) {
        return value == null ? 0 : Math.max(0, Math.min(100, value));
    }

    private String phaseFor(String nodeKey, List<Phase> phases) {
        return phases.stream()
                .filter(phase -> phase.nodes().stream().anyMatch(node -> node.nodeKey().equals(nodeKey)))
                .map(Phase::title)
                .findFirst()
                .orElse("your roadmap");
    }

    private String effectiveType(String rawType, String nodeKey, String phaseTitle) {
        String type = upper(rawType);
        String key = lower(nodeKey);
        String phase = lower(phaseTitle);

        // Preserve explicit specialist types from newer graphs.
        if (Set.of("PROJECT", "INTERVIEW", "MILESTONE", "JOB", "PLACEMENT", "SKILL").contains(type)) {
            return type;
        }
        if ("INTERVIEW_ROUND".equals(type)) {
            return "INTERVIEW";
        }

        // Compatibility for confirmed legacy graphs whose nodeType is TOPIC even for
        // project and placement nodes.
        if (key.startsWith("project-") || key.endsWith("-project") || "portfolio".equals(phase)) {
            return "PROJECT";
        }
        if (key.contains("interview")) {
            return "INTERVIEW";
        }
        if (key.contains("job") || key.contains("resume") || "placement".equals(phase)) {
            return "JOB";
        }
        return type.isBlank() ? "SKILL" : type;
    }

    private String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String upper(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private String lower(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String slug(String value) {
        String slug = lower(value).replace("&", " and ").replaceAll("[^a-z0-9]+", "-");
        return slug.replaceAll("(^-+|-+$)", "");
    }

    private record LearningState(int percent, String status) {
    }
}
