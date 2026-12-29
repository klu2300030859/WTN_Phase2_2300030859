package com.wtn.student;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface StudentRepository extends JpaRepository<Student,Long> {
  List<Student> findByDepartment(String department);
  List<Student> findByStudentName(String studentName);
  List<Student> findByMarksGreaterThan(Integer marks);
  boolean existsByEmail(String email);
  boolean existsByEmailAndStudentIdNot(String email, Long id);
  @Query("SELECT s FROM Student s WHERE s.marks = (SELECT MAX(x.marks) FROM Student x)")
  List<Student> findToppers();
  @Query("SELECT s FROM Student s WHERE s.department = :dept")
  Page<Student> pageByDepartment(@Param("dept") String dept, Pageable p);
}
