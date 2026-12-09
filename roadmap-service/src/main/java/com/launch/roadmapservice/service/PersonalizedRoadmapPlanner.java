package com.launch.roadmapservice.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.launch.roadmapservice.dto.request.GenerateRoadmapRequest;
import com.launch.roadmapservice.dto.request.GraphDtos.GenerateGraphRequest;

/**
 * Builds the six-stage summary roadmap used by the student overview.
 * Career selection is authoritative; education data is context and a fallback
 * only when the selected career is not present in the catalogue.
 */
@Component
public class PersonalizedRoadmapPlanner {

    private static final List<String> CAREER_FOUNDATIONS = List.of(
            "Quantitative Aptitude",
            "Logical Reasoning",
            "Verbal Ability",
            "Communication Skills",
            "Digital and Data Literacy");

    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("js", "javascript"),
            Map.entry("postgres", "postgresql"),
            Map.entry("powerbi", "powerbi"),
            Map.entry("oop", "objectorientedprogramming"),
            Map.entry("dsa", "datastructuresandalgorithms"),
            Map.entry("cicd", "continuousintegrationcontinuousdelivery"));

    private final CareerCatalogService careerCatalog;

    public PersonalizedRoadmapPlanner(CareerCatalogService careerCatalog) {
        this.careerCatalog = careerCatalog;
    }

    public Plan plan(GenerateRoadmapRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("GenerateRoadmapRequest is required");
        }

        String targetRole = firstNonBlank(request.getTargetRole(), request.getLearningGoal());
        if (targetRole.isBlank()) {
            throw new IllegalArgumentException("targetRole is required");
        }

        List<String> currentSkills = distinct(concat(request.getCurrentSkills(), request.getSkills()));
        String faculty = firstNonBlank(request.getFaculty(), request.getDiscipline());
        String branch = firstNonBlank(request.getBranch(), request.getSpecialization(), request.getFocus());
        String roadmapKey = firstNonBlank(request.getRoadmapKey(), slug(targetRole + " " + safe(request.getStack())));

        CareerDefinition career = careerCatalog.resolve(new GenerateGraphRequest(
                roadmapKey,
                targetRole,
                faculty,
                safe(request.getDegree()),
                branch,
                currentSkills));
        career = applyStackChoice(career, request.getStack(), targetRole);

        List<String> foundations = missing(CAREER_FOUNDATIONS, currentSkills);
        List<String> domain = missing(career.domain(), currentSkills);
        int coreCount = domain.isEmpty() ? 0 : Math.max(1, (domain.size() + 1) / 2);
        List<String> core = new ArrayList<>(domain.subList(0, coreCount));
        List<String> advanced = new ArrayList<>(domain.subList(coreCount, domain.size()));
        List<String> practice = missing(career.practice(), currentSkills);
        List<String> projects = distinct(career.projects());
        if (projects.isEmpty()) {
            projects = List.of(targetRole + " Capstone Project");
        }

        List<String> careerPreparation = missing(List.of(
                targetRole + " Resume and Portfolio",
                targetRole + " Interview Preparation",
                "Job Search and Application Strategy",
                "Professional Networking and Workplace Readiness"), currentSkills);

        List<String> missingSkills = distinct(concat(foundations, core, advanced, practice));
        List<PhasePlan> phases = List.of(
                new PhasePlan(1, "Career Foundations", foundations),
                new PhasePlan(2, "Core Competencies", core),
                new PhasePlan(3, "Advanced & Specialized Skills", advanced),
                new PhasePlan(4, "Applied Practice & Assessment", practice),
                new PhasePlan(5, "Projects & Portfolio", projects),
                new PhasePlan(6, "Career Preparation", careerPreparation));

        return new Plan(roadmapKey, targetRole, currentSkills, missingSkills, projects, phases);
    }

    /** Conservative matching: a broad skill never satisfies a compound requirement. */
    public boolean isMastered(String requirement, List<String> currentSkills) {
        String required = canonical(requirement);
        if (required.isBlank()) {
            return true;
        }
        Set<String> mastered = distinct(currentSkills).stream()
                .map(this::canonical)
                .filter(value -> !value.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (mastered.contains(required)) {
            return true;
        }

        String[] components = safe(requirement).split("(?i)\\s+(?:and|&)\\s+");
        if (components.length < 2) {
            return false;
        }
        for (String component : components) {
            String canonicalComponent = canonical(component);
            if (canonicalComponent.isBlank() || !mastered.contains(canonicalComponent)) {
                return false;
            }
        }
        return true;
    }

    private CareerDefinition applyStackChoice(CareerDefinition career, String stack, String targetRole) {
        String role = canonical(targetRole);
        if (!role.equals("fullstackengineer") && !role.equals("fullstackdeveloper")) {
            return career;
        }
        String selected = canonical(stack);
        if (!selected.equals("node") && !selected.equals("nodejs") && !selected.equals("python")) {
            return career;
        }
        String replacement = selected.equals("python") ? "Python and Django" : "Node.js and Express.js";
        List<String> domain = career.domain().stream()
                .map(topic -> canonical(topic).equals("javaandspringboot") ? replacement : topic)
                .toList();
        return new CareerDefinition(domain, career.practice(), career.projects());
    }

    private List<String> missing(List<String> requirements, List<String> currentSkills) {
        return distinct(requirements).stream()
                .filter(requirement -> !isMastered(requirement, currentSkills))
                .toList();
    }

    @SafeVarargs
    private final List<String> concat(List<String>... groups) {
        List<String> output = new ArrayList<>();
        if (groups != null) {
            for (List<String> group : groups) {
                if (group != null) {
                    output.addAll(group);
                }
            }
        }
        return output;
    }

    private List<String> distinct(List<String> values) {
        Map<String, String> ordered = new LinkedHashMap<>();
        if (values != null) {
            for (String value : values) {
                String cleaned = safe(value);
                String key = canonical(cleaned);
                if (!cleaned.isBlank() && !key.isBlank()) {
                    ordered.putIfAbsent(key, cleaned);
                }
            }
        }
        return List.copyOf(ordered.values());
    }

    private String canonical(String value) {
        String normalized = Normalizer.normalize(safe(value), Normalizer.Form.NFKD)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "");
        return ALIASES.getOrDefault(normalized, normalized);
    }

    private String slug(String value) {
        String slug = safe(value).toLowerCase(Locale.ROOT)
                .replace("&", " and ")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.isBlank() ? "career-roadmap" : slug;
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

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    public record PhasePlan(int phaseNumber, String title, List<String> skills) {
        public PhasePlan {
            skills = skills == null ? List.of() : List.copyOf(skills);
        }
    }

    public record Plan(
            String roadmapKey,
            String targetRole,
            List<String> currentSkills,
            List<String> missingSkills,
            List<String> projects,
            List<PhasePlan> phases) {
        public Plan {
            currentSkills = currentSkills == null ? List.of() : List.copyOf(currentSkills);
            missingSkills = missingSkills == null ? List.of() : List.copyOf(missingSkills);
            projects = projects == null ? List.of() : List.copyOf(projects);
            phases = phases == null ? List.of() : List.copyOf(phases);
        }
    }
}
