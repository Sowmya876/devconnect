package com.devconnect.DevConnect.dto.common;

/** Bounded summary of a Skill (no back-reference to developers). */
public record SkillSummaryDTO(Long id, String name, String category) {
}
