package com.wtn.student;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
@Service
public class StudentService {
  private final StudentRepository repo;
  public StudentService(StudentRepository repo){this.repo=repo;}
  public List<Student> all(){return repo.findAll();}
  public Student get(Long id){return repo.findById(id).orElseThrow(()->new StudentNotFoundException("Student not found: "+id));}
  public Student create(Student s){
    if(repo.existsByEmail(s.getEmail())) throw new DuplicateStudentException("Email already exists");
    s.setStudentId(null); return repo.save(s);
  }
  public Student update(Long id,Student s){
    get(id);
    if(repo.existsByEmailAndStudentIdNot(s.getEmail(),id)) throw new DuplicateStudentException("Email already exists");
    s.setStudentId(id); return repo.save(s);
  }
  public void delete(Long id){get(id); repo.deleteById(id);}
  public Page<Student> page(int page,int size,String sort){return repo.findAll(PageRequest.of(page,size,Sort.by(sort)));}
  public Page<Student> byDepartment(String d,int page,int size){return repo.pageByDepartment(d,PageRequest.of(page,size));}
  public List<Student> byName(String n){return repo.findByStudentName(n);}
  public List<Student> above(int m){
    if(m<0||m>100) throw new InvalidMarksException("Marks must be between 0 and 100");
    return repo.findByMarksGreaterThan(m);
  }
  public List<Student> toppers(){return repo.findToppers();}
}
