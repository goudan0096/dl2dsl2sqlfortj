package com.example.dl2dsl2sqlfortj.metadata.model;

public class DomainInfo {
    private String name;
    private String description;

    public DomainInfo() {}
    public DomainInfo(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
