package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;

/** One member inside a project request: which developer and in what role (default CONTRIBUTOR). */
public record ProjectMemberRequestDTO(Long developerId, MemberRole role) {
}
