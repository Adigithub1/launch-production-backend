package com.launch.roadmapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.launch.roadmapservice.dto.request.GenerateRoadmapRequest;

class PersonalizedRoadmapPlannerTest {

    private PersonalizedRoadmapPlanner planner;

    @BeforeEach
    void setUp() {
        planner = new PersonalizedRoadmapPlanner(new CareerCatalogService());
    }

    @Test
    void selectedCareerWinsOverDegreeAndBranchFallbacks() {
        GenerateRoadmapRequest request = request("Data Analyst");
        request.setDegree("B.E.");
        request.setBranch("Mechanical Engineering");

        var plan = planner.plan(request);

        assertEquals(6, plan.phases().size());
        assertTrue(plan.missingSkills().contains("SQL"));
        assertTrue(plan.missingSkills().contains("Power BI"));
        assertFalse(plan.missingSkills().contains("Engineering Mechanics"));
    }

    @Test
    void keepsCompoundRequirementUntilEveryComponentIsDemonstrated() {
        assertFalse(planner.isMastered("Java and Spring Boot", List.of("Java")));
        assertTrue(planner.isMastered("Java and Spring Boot", List.of("Java", "Spring Boot")));
    }

    @Test
    void removesOnlyDemonstratedSkillsAndKeepsProjects() {
        GenerateRoadmapRequest request = request("Data Analyst");
        request.setCurrentSkills(List.of("SQL", "Power BI"));

        var plan = planner.plan(request);

        assertEquals(List.of("SQL", "Power BI"), plan.currentSkills());
        assertFalse(plan.missingSkills().contains("SQL"));
        assertFalse(plan.missingSkills().contains("Power BI"));
        assertFalse(plan.projects().isEmpty());
    }

    @Test
    void usesSelectedFullStackTechnology() {
        GenerateRoadmapRequest request = request("Full Stack Developer");
        request.setStack("python");

        var plan = planner.plan(request);

        assertTrue(plan.missingSkills().contains("Python and Django"));
        assertFalse(plan.missingSkills().contains("Java and Spring Boot"));
    }

    private GenerateRoadmapRequest request(String role) {
        GenerateRoadmapRequest request = new GenerateRoadmapRequest();
        request.setTargetRole(role);
        request.setRoadmapKey(role.toLowerCase().replace(' ', '-'));
        return request;
    }
}
