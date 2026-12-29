# Lab Practice Exercises

## Completed
- student-service: REST CRUD, JPA + MySQL, pagination/sorting, relationships, JPQL, exceptions, validation, JUnit/Mockito/MockMvc, Swagger
- typescript: variables, functions, loops, conditions, classes, inheritance, interfaces

## Pending
Microservices, Eureka, Gateway, Resilience4J, Kafka, GenAI, React, Node.js, Angular, capstone lab

## Run
    cd student-service
    set DB_PASSWORD=your_mysql_password   (Windows CMD)
    mvn test
    mvn spring-boot:run

Swagger UI: http://localhost:8081/swagger-ui.html

Postman: POST http://localhost:8081/students
    {"studentName":"Asha","department":"CSE","email":"asha@example.com","marks":82}
Then GET /students, GET /students/1, PUT /students/1, DELETE /students/1
