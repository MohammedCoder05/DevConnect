package com.devconnect.repository;

import com.devconnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    Optional<Developer> findByEmail(String email);

    Optional<Developer> findByEmailIgnoreCase(String email);

    List<Developer> findByNameContainingIgnoreCase(String name);

    Optional<Developer> findByEmailAndName(String email, String name);

    @Query("SELECT DISTINCT d FROM Developer d " +
           "JOIN d.skills s " +
           "WHERE LOWER(s) = LOWER(:skillName)")
    List<Developer> findBySkillName(@Param("skillName") String skillName);

    @Query(value = "SELECT * FROM developers WHERE created_at > NOW() - INTERVAL '7 days'",
           nativeQuery = true)
    List<Developer> findRecentlyJoined();
}
