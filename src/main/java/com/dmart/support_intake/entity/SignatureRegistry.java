package com.dmart.support_intake.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "signature_registry")
public class SignatureRegistry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_code", nullable = false)
    private String projectCode;

    @Column(name = "pattern_name", nullable = false)
    private String patternName;

    @Column(name = "category", nullable = false)
    private String category;

    @Column(name = "default_severity")
    private String defaultSeverity;

    @Column(name = "standard_effort_mins")
    private Integer standardEffortMins;

    // Constructors, Getters and Setters
    public SignatureRegistry() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getProjectCode() { return projectCode; }
    public void setProjectCode(String projectCode) { this.projectCode = projectCode; }
    public String getPatternName() { return patternName; }
    public void setPatternName(String patternName) { this.patternName = patternName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDefaultSeverity() { return defaultSeverity; }
    public void setDefaultSeverity(String defaultSeverity) { this.defaultSeverity = defaultSeverity; }
    public Integer getStandardEffortMins() { return standardEffortMins; }
    public void setStandardEffortMins(Integer standardEffortMins) { this.standardEffortMins = standardEffortMins; }
}