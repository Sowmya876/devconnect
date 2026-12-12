package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    /** Derived: SELECT * FROM projects ORDER BY project_id */
    List<Project> findAllByOrderByProjectIdAsc();

    /** Duplicate rule: one owner cannot have two projects with the same title (case-insensitive). */
    boolean existsByOwnerDeveloperIdAndTitleIgnoreCase(Long ownerId, String title);

    /** Same rule on update, ignoring the project being updated. */
    boolean existsByOwnerDeveloperIdAndTitleIgnoreCaseAndProjectIdNot(Long ownerId, String title, Long projectId);

    /**
     * Projects for a developer, using both relationships in the model:
     *   Project.owner (ManyToOne)  and  Project.members -> ProjectMember.developer.
     * LEFT JOIN so projects with no members are still found through the owner;
     * DISTINCT so a project is returned once even if the developer is owner AND member.
     */
    @Query("SELECT DISTINCT p FROM Project p JOIN p.owner o " +
            "LEFT JOIN p.members m LEFT JOIN m.developer md " +
            "WHERE o.developerId = :developerId OR md.developerId = :developerId " +
            "ORDER BY p.projectId")
    List<Project> findProjectsByDeveloperId(@Param("developerId") Long developerId);

    /**
     * Skill-based project search.
     * Group B's Project has no skill column of its own, so a project "uses" a skill when its
     * owner or any of its members has that skill (Project -> owner/members -> Developer.skills -> Skill).
     */
    @Query("SELECT DISTINCT p FROM Project p " +
            "LEFT JOIN p.owner o LEFT JOIN o.skills os " +
            "LEFT JOIN p.members m LEFT JOIN m.developer md LEFT JOIN md.skills ms " +
            "WHERE LOWER(os.name) = LOWER(:skillName) OR LOWER(ms.name) = LOWER(:skillName) " +
            "ORDER BY p.projectId")
    List<Project> findProjectsBySkill(@Param("skillName") String skillName);
}
