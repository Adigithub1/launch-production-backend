package com.launch.roadmapservice.dto.response;

import java.util.List;

public final class SharedRoadmapDtos {
    private SharedRoadmapDtos() {
    }

    public record Progress(int completed, int total, int percent) {
    }

    public record Metric(String key, String label, int completed, int total, String definition) {
    }

    public record Target(String type, String ref, String route) {
    }

    public record Node(String nodeKey, String type, String title, String outcome, String status, int percent,
            int position, List<String> prerequisites, Target target) {
    }

    public record Phase(String phaseKey, int position, String title, String outcome, Progress progress,
            List<Node> nodes) {
    }

    public record Edge(String fromNodeKey, String toNodeKey, String kind) {
    }

    public record NextAction(String nodeKey, String title, String reason, String route) {
    }

    public record RoadmapResponse(Long studentRoadmapId, Long studentId, String roadmapKey, int version,
            String title, String label, Progress overall, List<Metric> metrics, NextAction nextAction,
            List<Phase> phases, List<Edge> edges, String preferredView) {
    }

    public record PreferenceRequest(String roadmapView) {
    }

    public record PreferenceResponse(Long studentId, String roadmapView) {
    }
}
