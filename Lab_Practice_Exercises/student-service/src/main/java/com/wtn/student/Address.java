package com.wtn.student;
import jakarta.persistence.*;
@Entity
public class Address {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  private String city;
  
  public Long getId(){return id;} public void setId(Long v){id=v;}
  public String getCity(){return city;} public void setCity(String v){city=v;}
}
