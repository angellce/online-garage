package mk.onlinegarage.web;

import java.util.Map;
import mk.onlinegarage.service.ShopException;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
class ErrorHandler {
    @ExceptionHandler ResponseEntity<?> shop(ShopException e) { return body(e.status, e.getMessage()); }
    @ExceptionHandler ResponseEntity<?> invalid(MethodArgumentNotValidException e) {
        return body(HttpStatus.BAD_REQUEST, e.getBindingResult().getFieldErrors().stream()
                .min(java.util.Comparator.comparing(f -> !"NotBlank".equals(f.getCode()))).map(f -> f.getDefaultMessage()).orElse("Провери ги внесените податоци."));
    }
    @ExceptionHandler ResponseEntity<?> unreadable(HttpMessageNotReadableException e) { return body(HttpStatus.BAD_REQUEST, "Провери ги внесените податоци."); }
    @ExceptionHandler({DataIntegrityViolationException.class, PessimisticLockingFailureException.class})
    ResponseEntity<?> race() { return body(HttpStatus.CONFLICT, "Некој друг беше побрз. Освежи ја страницата и пробај повторно."); }

    private static ResponseEntity<?> body(HttpStatus s, String m) { return ResponseEntity.status(s).body(Map.of("message", m)); }
}
