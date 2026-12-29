package com.wtn.student;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/students")
public class StudentController {
  private final StudentService service;
  public StudentController(StudentService s){service=s;}
  @Operation(summary="List all students") @GetMapping public List<Student> all(){return service.all();}
  @Operation(summary="Get a student by ID") @ApiResponse(responseCode="200") @ApiResponse(responseCode="404",description="Not found")
  @GetMapping("/{id}") public Student get(@PathVariable Long id){return service.get(id);}
  @Operation(summary="Create a student") @ApiResponse(responseCode="201") @ApiResponse(responseCode="409",description="Duplicate email")
  @PostMapping @ResponseStatus(HttpStatus.CREATED) public Student create(@Valid @RequestBody Student s){return service.create(s);}
  @Operation(summary="Update a student") @PutMapping("/{id}") public Student update(@PathVariable Long id,@Valid @RequestBody Student s){return service.update(id,s);}
  @Operation(summary="Delete a student") @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id){service.delete(id);}
  @Operation(summary="Paginate and sort by studentName or marks") @GetMapping("/page")
  public Page<Student> page(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="5") int size,@RequestParam(defaultValue="studentName") String sort){return service.page(page,size,sort);}
  @GetMapping("/department/{d}") public Page<Student> dept(@PathVariable String d,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="5") int size){return service.byDepartment(d,page,size);}
  @GetMapping("/name/{n}") public List<Student> name(@PathVariable String n){return service.byName(n);}
  @GetMapping("/marks-above/{m}") public List<Student> above(@PathVariable int m){return service.above(m);}
  @GetMapping("/toppers") public List<Student> toppers(){return service.toppers();}
}
