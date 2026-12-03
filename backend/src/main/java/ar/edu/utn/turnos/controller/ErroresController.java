package ar.edu.utn.turnos.controller;

import ar.edu.utn.turnos.service.ReglaException;
import java.util.Map;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ErroresController {
  @ExceptionHandler(ReglaException.class)
  ResponseEntity<?> regla(ReglaException e) {
    return respuesta(e.status(), e.getMessage());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<?> validacion(MethodArgumentNotValidException e) {
    return respuesta(
        HttpStatus.BAD_REQUEST,
        e.getBindingResult().getFieldErrors().stream()
            .map(f -> f.getField() + ": " + f.getDefaultMessage())
            .findFirst()
            .orElse("Revisá los datos."));
  }

  @ExceptionHandler({
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class
  })
  ResponseEntity<?> formato(Exception e) {
    return respuesta(HttpStatus.BAD_REQUEST, "Revisá el formato de los datos enviados.");
  }

  @ExceptionHandler({DataIntegrityViolationException.class, CannotAcquireLockException.class})
  ResponseEntity<?> conflicto(Exception e) {
    return respuesta(
        HttpStatus.CONFLICT,
        "La operación entra en conflicto con datos existentes. Actualizá y reintentá.");
  }

  private ResponseEntity<?> respuesta(HttpStatus s, String m) {
    return ResponseEntity.status(s).body(Map.of("mensaje", m));
  }
}
