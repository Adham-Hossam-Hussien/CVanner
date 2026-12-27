package com.example.resumeats.dto;

import java.util.Set;

// A skill, and the different ways the text wrote it: "PostgreSQL" may be written "Postgres"
public record FoundSkill(String name, Set<String> words) {
}
