package com.devconnect.repository;

import com.devconnect.model.Developer;
import com.devconnect.model.Skill;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    Optional<Developer> findByEmailIgnoreCase(String email);

    boolean existsByEmail(String email);

    List<Developer> findByNameContainingIgnoreCase(String name);

    @EntityGraph(attributePaths = {"skills"})
    Optional<Developer> findWithSkillsById(Long id);

    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE s = :skill")
    List<Developer> findBySkillsContaining(@Param("skill") Skill skill);

    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Developer> findBySkillName(@Param("skillName") String skillName);

    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE LOWER(s.name) = LOWER(:skillName)")
    Page<Developer> findBySkillName(@Param("skillName") String skillName, Pageable pageable);

    @Query("SELECT DISTINCT d FROM Developer d LEFT JOIN FETCH d.skills")
    List<Developer> findAllWithSkills();
}
