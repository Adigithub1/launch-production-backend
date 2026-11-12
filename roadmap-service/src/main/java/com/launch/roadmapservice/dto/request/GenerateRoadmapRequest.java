package com.launch.roadmapservice.dto.request;

import java.util.ArrayList;
import java.util.List;

public class GenerateRoadmapRequest {

    private String roadmapKey;
    private String targetRole;
    private String stack;
    private String faculty;
    private String degree;
    private String branch;
    private List<String> currentSkills = new ArrayList<>();

    public String getRoadmapKey() {
        return roadmapKey;
    }

    public void setRoadmapKey(String roadmapKey) {
        this.roadmapKey = roadmapKey;
    }

    public String getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(String targetRole) {
        this.targetRole = targetRole;
    }

    public String getStack() {
        return stack;
    }

    public void setStack(String stack) {
        this.stack = stack;
    }

    public String getFaculty() {
        return faculty;
    }

    public void setFaculty(String faculty) {
        this.faculty = faculty;
    }

    public String getDegree() {
        return degree;
    }

    public void setDegree(String degree) {
        this.degree = degree;
    }

    public String getBranch() {
        return branch;
    }

    public void setBranch(String branch) {
        this.branch = branch;
    }

    public List<String> getCurrentSkills() {
        return currentSkills;
    }

    public void setCurrentSkills(List<String> currentSkills) {
        this.currentSkills = currentSkills == null
                ? new ArrayList<>()
                : new ArrayList<>(currentSkills);
    }
}
