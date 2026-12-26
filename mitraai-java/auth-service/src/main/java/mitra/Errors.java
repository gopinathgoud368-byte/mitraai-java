package mitra;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestControllerAdvice
class Errors {
  @ExceptionHandler(ResponseStatusException.class)
  ResponseEntity<Map<String,String>> handle(ResponseStatusException e){
    return ResponseEntity.status(e.getStatusCode()).body(Map.of("error",String.valueOf(e.getReason())));
  }
}
