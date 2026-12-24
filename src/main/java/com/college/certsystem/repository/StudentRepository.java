package com.college.certsystem.repository;

import com.college.certsystem.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByEmailIgnoreCaseAndDeletedFalse(String email);
    Optional<Student> findByRegistrationNumberIgnoreCaseAndDeletedFalse(String registrationNumber);
    Optional<Student> findByIdAndDeletedFalse(Long id);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);
    long countByDeletedFalse();
    long countByActiveTrueAndDeletedFalse();

    @Query("""
        SELECT s FROM Student s
        WHERE s.deleted = false
          AND (:active IS NULL OR s.active = :active)
          AND (:department IS NULL OR :department = '' OR LOWER(s.department) = LOWER(:department))
          AND (:search IS NULL OR :search = ''
               OR LOWER(s.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(s.registrationNumber) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(s.email) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(s.course) LIKE LOWER(CONCAT('%', :search, '%')))
    """)
    Page<Student> searchStudents(
            @Param("search") String search,
            @Param("department") String department,
            @Param("active") Boolean active,
            Pageable pageable);
}
