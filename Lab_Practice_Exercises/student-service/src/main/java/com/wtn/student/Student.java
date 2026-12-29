package com.wtn.student;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.*;
@Entity
public class Student {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long studentId;
  @NotBlank private String studentName;
  @NotBlank private String department;
  @NotBlank @Email @Column(unique=true) private String email;
  @NotNull @Min(0) @Max(100) private Integer marks;
  @OneToOne(cascade=CascadeType.ALL) private Address address;
  @ManyToOne private Department departmentRef;
  @ManyToMany private Set<Course> courses = new HashSet<>();
  public Student(){}
  public Student(String n,String d,String e,Integer m){studentName=n;department=d;email=e;marks=m;}
  public Long getStudentId(){return studentId;} public void setStudentId(Long v){studentId=v;}
  public String getStudentName(){return studentName;} public void setStudentName(String v){studentName=v;}
  public String getDepartment(){return department;} public void setDepartment(String v){department=v;}
  public String getEmail(){return email;} public void setEmail(String v){email=v;}
  public Integer getMarks(){return marks;} public void setMarks(Integer v){marks=v;}
  public Address getAddress(){return address;} public void setAddress(Address v){address=v;}
  public Department getDepartmentRef(){return departmentRef;} public void setDepartmentRef(Department v){departmentRef=v;}
  public Set<Course> getCourses(){return courses;} public void setCourses(Set<Course> v){courses=v;}
}
