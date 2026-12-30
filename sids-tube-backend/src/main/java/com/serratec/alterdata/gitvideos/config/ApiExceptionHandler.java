package com.serratec.alterdata.gitvideos.config;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> tratar(ResponseStatusException e) {
        String mensagem = e.getReason() != null ? e.getReason() : "Erro ao processar a solicitação";
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", mensagem));
    }

    // Diz qual campo foi recusado e por quê
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> tratar(MethodArgumentNotValidException e) {
        String mensagem = e.getBindingResult().getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .distinct()
                .sorted()
                .collect(Collectors.joining(". ", "", "."));
        return ResponseEntity.badRequest().body(Map.of("message", mensagem));
    }
}
