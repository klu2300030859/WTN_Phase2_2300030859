package com.wtn.student;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
@ControllerAdvice
public class GlobalExceptionHandler {
  private ResponseEntity<Map<String,String>> err(HttpStatus s,String m){return ResponseEntity.status(s).body(Map.of("error",m));}
  @ExceptionHandler(StudentNotFoundException.class) ResponseEntity<?> nf(Exception e){return err(HttpStatus.NOT_FOUND,e.getMessage());}
  @ExceptionHandler(DuplicateStudentException.class) ResponseEntity<?> dup(Exception e){return err(HttpStatus.CONFLICT,e.getMessage());}
  @ExceptionHandler(InvalidMarksException.class) ResponseEntity<?> marks(Exception e){return err(HttpStatus.BAD_REQUEST,e.getMessage());}
  @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<?> invalid(MethodArgumentNotValidException e){
    Map<String,String> m=new HashMap<>();
    e.getBindingResult().getFieldErrors().forEach(f->m.put(f.getField(),f.getDefaultMessage()));
    return ResponseEntity.badRequest().body(m);
  }
}
