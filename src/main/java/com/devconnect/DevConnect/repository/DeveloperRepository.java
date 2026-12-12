package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * DeveloperRepository provides all database operations for Developer entities.
 *
 * Inherited from JpaRepository (no code needed): save, findById, findAll, existsById, deleteById, count ...
 */
@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    // ─── Derived Query Methods ────────────────────────────────────

    /** SELECT * FROM developers WHERE email = ? */
    Optional<Developer> findByEmail(String email);

    /** SELECT * FROM developers WHERE email LIKE %domainName% */
    List<Developer> findByEmailContaining(String domainName);

    /** SELECT * FROM developers WHERE phone_number = ? */
    Optional<Developer> findByPhoneNumber(String phoneNumber);

    /** SELECT * FROM developers WHERE email = ? OR phone_number = ? */
    Optional<Developer> findByEmailOrPhoneNumber(String email, String phoneNumber);

    // Existence checks used for the duplicate rules (email, phone, LinkedIn, GitHub are UNIQUE columns).
    // On create we check the value against every row ...
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhoneNumber(String phoneNumber);
    boolean existsByLinkedInURL(String linkedInURL);
    boolean existsByGithubInURL(String githubInURL);

    // ... on update we check against every row EXCEPT the developer being updated.
    boolean existsByEmailIgnoreCaseAndDeveloperIdNot(String email, Long developerId);
    boolean existsByPhoneNumberAndDeveloperIdNot(String phoneNumber, Long developerId);
    boolean existsByLinkedInURLAndDeveloperIdNot(String linkedInURL, Long developerId);
    boolean existsByGithubInURLAndDeveloperIdNot(String githubInURL, Long developerId);

    /**
     * Skill-based search (custom JPQL).
     * JPQL uses entity/field names: Developer.skills -> Skill.name.
     * DISTINCT prevents the same developer appearing twice because of the collection join.
     */
    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s " +
            "WHERE LOWER(s.name) = LOWER(:skillName) " +
            "ORDER BY d.developerId")
    List<Developer> findDevelopersBySkill(@Param("skillName") String skillName);
}
