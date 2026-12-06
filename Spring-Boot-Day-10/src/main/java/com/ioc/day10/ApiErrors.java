package com.ioc.day10;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import java.util.Map;
@RestControllerAdvice public class ApiErrors {
 @ExceptionHandler(IllegalArgumentException.class) public ResponseEntity<Map<String,String>> handle(IllegalArgumentException e){return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",e.getMessage()));}
}
