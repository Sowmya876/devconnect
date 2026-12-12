package com.devconnect.DevConnect.dto.common;

/** Bounded summary of a Developer, used inside project responses. */
public record DeveloperSummaryDTO(Long id, String name, String email) {
}
