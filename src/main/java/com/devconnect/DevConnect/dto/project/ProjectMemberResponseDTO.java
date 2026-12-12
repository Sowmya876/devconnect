package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;

import java.time.LocalDateTime;

/** Bounded view of a ProjectMember: developer id + name, role and join time. */
public record ProjectMemberResponseDTO(Long developerId, String developerName, MemberRole role, LocalDateTime joinedAt) {
}
