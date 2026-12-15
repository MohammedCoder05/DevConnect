package com.devconnect.repository;

import com.devconnect.model.Developer;
import com.devconnect.model.Project;
import com.devconnect.model.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByOwner(Developer owner);

    List<Project> findByStatus(ProjectStatus status);

    long countByStatus(ProjectStatus status);

    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN FETCH p.owner LEFT JOIN FETCH p.techStack WHERE p.status = :status")
    List<Project> findByStatusWithTechStack(@Param("status") ProjectStatus status);

    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN FETCH p.owner LEFT JOIN FETCH p.techStack")
    List<Project> findAllWithOwnerAndTechStack();

    @Query("SELECT p FROM Project p LEFT JOIN FETCH p.owner LEFT JOIN FETCH p.techStack WHERE p.id = :id")
    Optional<Project> findByIdWithOwnerAndTechStack(@Param("id") Long id);

    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN FETCH p.owner JOIN p.techStack s WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Project> findBySkillName(@Param("skillName") String skillName);

    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN FETCH p.owner LEFT JOIN FETCH p.techStack LEFT JOIN p.members m " +
           "WHERE p.owner.id = :developerId OR m.developer.id = :developerId")
    List<Project> findByDeveloperId(@Param("developerId") Long developerId);
}
