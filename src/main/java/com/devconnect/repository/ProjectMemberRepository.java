package com.devconnect.repository;

import com.devconnect.model.Developer;
import com.devconnect.model.Project;
import com.devconnect.model.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    List<ProjectMember> findByProject(Project project);

    @Query("SELECT pm FROM ProjectMember pm JOIN FETCH pm.developer WHERE pm.project.id = :projectId")
    List<ProjectMember> findByProjectIdWithDeveloper(@Param("projectId") Long projectId);

    boolean existsByProjectAndDeveloper(Project project, Developer developer);

    long countByProject(Project project);

    long countByProjectAndStatus(Project project, String status);
}
