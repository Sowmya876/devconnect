package com.devconnect.DevConnect.dto.developer;

import jakarta.validation.constraints.*;

import java.util.List;

/**
 * Request body for POST /api/v1/developers.
 *
 * Server-controlled fields (developerId, createdAt, updatedAt) are deliberately NOT here.
 * Skills are sent as a list of skill names; the service resolves each name to an existing
 * Skill row (case-insensitive) or creates it.
 *
 * The validation annotations document the contract; they are not enforced with @Valid
 * because Bean Validation is outside the scope of Lab 01. The service checks required fields.
 */
public class CreateDeveloperRequestDTO {

    @NotBlank(message = "Name is required and must not be blank")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Email is required and must not be blank")
    @Email(message = "Email must be a valid email address")
    private String email;

    @NotBlank(message = "Phone Number is required and must not be blank")
    @Pattern(
            regexp = "^\\+?[0-9]{10,15}$",
            message = "Phone number must contain 10 to 15 digits and may start with +"
    )
    private String phoneNumber;

    @NotBlank(message = "Bio is required")
    @Size(max = 2000, message = "Bio must not exceed 2000 characters")
    private String bio;

    private String city;

    @DecimalMin(value = "0.0", message = "Years of experience cannot be negative")
    @DecimalMax(value = "60.0", message = "Years of experience cannot exceed 60")
    private Double yearsOfExperience;

    private String gitHubUrl;

    @Size(max = 255, message = "LinkedIn URL must not exceed 255 characters")
    private String linkedInUrl;

    /** Skill names, e.g. ["Java", "Spring Boot"]. Optional. */
    private List<String> skills;

    public CreateDeveloperRequestDTO() {
        // Default constructor required by Jackson for JSON deserialization
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public Double getYearsOfExperience() { return yearsOfExperience; }
    public void setYearsOfExperience(Double yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; }

    public String getGitHubUrl() { return gitHubUrl; }
    public void setGitHubUrl(String gitHubUrl) { this.gitHubUrl = gitHubUrl; }

    public String getLinkedInUrl() { return linkedInUrl; }
    public void setLinkedInUrl(String linkedInUrl) { this.linkedInUrl = linkedInUrl; }

    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }
}
