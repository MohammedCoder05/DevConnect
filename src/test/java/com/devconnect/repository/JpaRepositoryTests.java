package com.devconnect.repository;

import com.devconnect.model.Developer;
import com.devconnect.model.MemberRole;
import com.devconnect.model.Project;
import com.devconnect.model.ProjectMember;
import com.devconnect.model.ProjectStatus;
import com.devconnect.model.Skill;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class JpaRepositoryTests {

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Test
    void developerSkillAndProjectRelationshipsAndQueriesWork() {
        Skill java = skillRepository.save(new Skill("Java", "Backend"));
        Skill spring = skillRepository.save(new Skill("Spring Boot", "Backend"));

        Developer dev = new Developer("Riya Sharma", "riya@devconnect.io");
        dev.setBio("Backend engineer");
        dev.setSkills(List.of(java, spring));
        Developer savedDev = developerRepository.save(dev);

        assertNotNull(savedDev.getId());
        assertEquals(1, developerRepository.findAllWithSkills().size());
        assertEquals(1, developerRepository.findBySkillName("java").size());

        Project project = new Project();
        project.setTitle("DevConnect");
        project.setDescription("Collaboration platform for engineers");
        project.setOwner(savedDev);
        project.setStatus(ProjectStatus.OPEN);
        project.setTechStack(List.of(java, spring));
        Project savedProject = projectRepository.save(project);

        ProjectMember member = new ProjectMember();
        member.setProject(savedProject);
        member.setDeveloper(savedDev);
        member.setRole(MemberRole.OWNER);
        projectMemberRepository.save(member);

        assertEquals(1, projectRepository.findByStatus(ProjectStatus.OPEN).size());
        assertEquals(1, projectRepository.findByStatusWithTechStack(ProjectStatus.OPEN).size());
        assertEquals(1, projectRepository.findBySkillName("spring boot").size());
        assertEquals(1, projectRepository.findByDeveloperId(savedDev.getId()).size());
        assertTrue(projectMemberRepository.existsByProjectAndDeveloper(savedProject, savedDev));
        assertEquals(1, projectMemberRepository.countByProject(savedProject));
    }
}
