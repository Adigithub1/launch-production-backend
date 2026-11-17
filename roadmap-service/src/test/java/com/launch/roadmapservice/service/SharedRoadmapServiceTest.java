package com.launch.roadmapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.launch.roadmapservice.entity.GraphRoadmap;
import com.launch.roadmapservice.entity.GraphRoadmapEdge;
import com.launch.roadmapservice.entity.GraphRoadmapNode;
import com.launch.roadmapservice.repository.GraphRoadmapEdgeRepository;
import com.launch.roadmapservice.repository.GraphRoadmapNodeRepository;
import com.launch.roadmapservice.repository.GraphRoadmapRepository;
import com.launch.roadmapservice.repository.StudentRoadmapPreferenceRepository;

@ExtendWith(MockitoExtension.class)
class SharedRoadmapServiceTest {
    @Mock GraphRoadmapRepository roadmaps;
    @Mock GraphRoadmapNodeRepository nodes;
    @Mock GraphRoadmapEdgeRepository edges;
    @Mock LearningProgressReader learningProgress;
    @Mock StudentRoadmapPreferenceRepository preferences;

    private SharedRoadmapService service;

    @BeforeEach
    void setup() {
        service = new SharedRoadmapService(roadmaps, nodes, edges, learningProgress, preferences);
    }

    @Test
    void derivesLockedStateAndSharedProgressFromPrerequisites() {
        GraphRoadmap roadmap = new GraphRoadmap();
        roadmap.setId(9L);
        roadmap.setStudentId(5L);
        roadmap.setRoadmapKey("data-engineer");
        roadmap.setTargetRole("Data Engineer");
        roadmap.setLabel("Data Engineer roadmap");

        GraphRoadmapNode first = node(1L, "sql-select", "SELECT", "Foundations", 1, "COMPLETED");
        GraphRoadmapNode second = node(2L, "sql-joins", "Joins", "Foundations", 2, "AVAILABLE");
        // Confirmed legacy data labels project nodes as TOPIC; phase/key inference must
        // still expose a PROJECT destination.
        GraphRoadmapNode third = node(3L, "pipeline-project", "Pipeline project", "Portfolio", 3, "AVAILABLE");

        GraphRoadmapEdge firstEdge = edge(1L, "sql-select", "sql-joins");
        GraphRoadmapEdge secondEdge = edge(2L, "sql-joins", "pipeline-project");

        when(roadmaps.findByStudentIdAndRoadmapKey(5L, "data-engineer")).thenReturn(Optional.of(roadmap));
        when(nodes.findByRoadmapIdOrderByDisplayOrder(9L)).thenReturn(List.of(first, second, third));
        when(edges.findByRoadmapId(9L)).thenReturn(List.of(firstEdge, secondEdge));
        when(learningProgress.forRoadmap(5L, "data-engineer")).thenReturn(List.of());
        when(preferences.findByStudentId(5L)).thenReturn(Optional.empty());

        var response = service.get(5L, "data-engineer");

        assertEquals(33, response.overall().percent());
        assertEquals("NOT_STARTED", response.phases().get(0).nodes().get(1).status());
        assertEquals("LOCKED", response.phases().get(1).nodes().get(0).status());
        assertEquals("/student/learning/topics/sql-joins", response.nextAction().route());
        assertEquals("PROJECT", response.phases().get(1).nodes().get(0).type());
        assertEquals("/student/projects?roadmapNode=pipeline-project",
                response.phases().get(1).nodes().get(0).target().route());
        assertEquals(1, response.metrics().get(1).total());
        assertEquals("overview", response.preferredView());
    }

    private GraphRoadmapNode node(Long id, String key, String title, String phase, int order, String status) {
        GraphRoadmapNode node = new GraphRoadmapNode();
        node.setId(id);
        node.setRoadmapId(9L);
        node.setNodeKey(key);
        node.setTitle(title);
        node.setDescription(title + " outcome");
        node.setNodeType("TOPIC");
        node.setPhaseTitle(phase);
        node.setDisplayOrder(order);
        node.setPositionX(order * 100);
        node.setPositionY(100);
        node.setStatus(status);
        return node;
    }

    private GraphRoadmapEdge edge(Long id, String source, String target) {
        GraphRoadmapEdge edge = new GraphRoadmapEdge();
        edge.setId(id);
        edge.setRoadmapId(9L);
        edge.setEdgeKey(source + "--" + target);
        edge.setSourceNodeKey(source);
        edge.setTargetNodeKey(target);
        return edge;
    }
}
