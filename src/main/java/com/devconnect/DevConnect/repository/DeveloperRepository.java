package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;

/**
 * DeveloperRepository provides all database operations for Developer entities.
 *
 * JpaRepository<Developer, Long> means:
 *   - Developer: the entity type this repository manages
 *   - Long: the type of the entity's @Id field
 *
 * Spring Data JPA auto-generates the implementation at startup.
 * We write ZERO SQL for standard CRUD operations.
 */
@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    // ─── Methods Inherited from JpaRepository ────────────────────
    // These are automatically available — no implementation needed:
    //
    // Developer save(Developer developer)        → INSERT or UPDATE
    // Optional<Developer> findById(Long id)      → SELECT WHERE id = ?
    // List<Developer> findAll()                  → SELECT * FROM developers
    // Page<Developer> findAll(Pageable pageable) → paginated SELECT
    // void deleteById(Long id)                   → DELETE WHERE id = ?
    // boolean existsById(Long id)                → SELECT COUNT WHERE id = ?
    // long count()                               → SELECT COUNT(*)
    // void deleteAll()                           → DELETE all rows


    // ─── Derived Query Methods ────────────────────────────────────
    // Spring reads the method NAME and generates SQL automatically.
    // This is called "Query Method Derivation".

    /**
     * Derived Query : SELECT * FROM developers WHERE email = ?
     * @param email
     * @return
     */
    Optional<Developer> findByEmail(String email);

    /*
    SELECT * FROM developers WHERE email LIKE %domainName%
     */
    List<Developer> findByEmailContaining(String domainName);

    /**
     * Derived Query : SELECT * FROM developers WHERE phone_number = ?
     * @param phoneNumber
     * @return
     */
    Optional<Developer> findByPhoneNumber(String phoneNumber);

    /**
     * Custom JPQL query for skill-based search.
     * JPQL (Java Persistence Query Language) uses entity class names and field names,
     * not table/column names.
     *
     * This query:
     *   - Selects distinct Developer objects
     *   - Joins on the skills collection
     *   - Filters where skill name matches (case insensitive)
     */
    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s" +
            " WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Developer> findDevelopersBySkill(@Param("skillName") String skill);

    /**
     * Derived Query : SELECT * FROM developers WHERE email = ? OR phone_number = ?
     * @param phoneNumber
     * @param email
     * @return
     */
    Optional<Developer> findByEmailOrPhoneNumber(String email, String phoneNumber);

    boolean existsByEmailOrPhoneNumber(String email, String phoneNumber);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByLinkedInURL(String linkedInURL);

    boolean existsByGithubInURL(String githubInURL);

    boolean existsByEmailAndDeveloperIdNot(String email, Long developerId);

    boolean existsByPhoneNumberAndDeveloperIdNot(String phoneNumber, Long developerId);

    boolean existsByLinkedInURLAndDeveloperIdNot(String linkedInURL, Long developerId);

    boolean existsByGithubInURLAndDeveloperIdNot(String githubInURL, Long developerId);



}
