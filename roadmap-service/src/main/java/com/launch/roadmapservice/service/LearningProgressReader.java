package com.launch.roadmapservice.service;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Reads the existing learning_courses table without making roadmap-service an
 * owner of that table. If the services use separate databases and the legacy
 * table is unavailable, the graph status remains the fallback source.
 */
@Component
public class LearningProgressReader {
    private final JdbcTemplate jdbc;

    public LearningProgressReader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<LearningSnapshot> forRoadmap(Long studentId, String roadmapKey) {
        try {
            return jdbc.query("""
                    SELECT node_key, progress, status
                    FROM learning_courses
                    WHERE student_id = ? AND lower(roadmap_key) = lower(?)
                    """,
                    (result, row) -> new LearningSnapshot(
                            result.getString("node_key"),
                            result.getObject("progress", Integer.class),
                            result.getString("status")),
                    studentId, roadmapKey);
        } catch (DataAccessException unavailableLegacyTable) {
            return List.of();
        }
    }

    public record LearningSnapshot(String nodeKey, Integer progress, String status) {
    }
}
