package com.wtn.student;
import jakarta.persistence.*;
@Entity
public class Department {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  private String name;
  @OneToMany(mappedBy="departmentRef") @com.fasterxml.jackson.annotation.JsonIgnore private java.util.List<Student> students;
  public Long getId(){return id;} public void setId(Long v){id=v;}
  public String getName(){return name;} public void setName(String v){name=v;}
}
