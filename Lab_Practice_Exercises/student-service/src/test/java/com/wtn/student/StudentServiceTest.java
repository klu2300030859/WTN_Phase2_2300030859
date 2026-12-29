package com.wtn.student;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
@ExtendWith(MockitoExtension.class)
class StudentServiceTest {
  @Mock StudentRepository repo;
  @InjectMocks StudentService service;
  Student s=new Student("Asha","CSE","asha@example.com",80);
  @Test void creates(){when(repo.save(s)).thenReturn(s); assertSame(s,service.create(s)); verify(repo).save(s);}
  @Test void retrieves(){when(repo.findById(1L)).thenReturn(Optional.of(s)); assertEquals("Asha",service.get(1L).getStudentName());}
  @Test void notFound(){when(repo.findById(9L)).thenReturn(Optional.empty()); assertThrows(StudentNotFoundException.class,()->service.get(9L));}
  @Test void deletes(){when(repo.findById(1L)).thenReturn(Optional.of(s)); service.delete(1L); verify(repo).deleteById(1L);}
}
