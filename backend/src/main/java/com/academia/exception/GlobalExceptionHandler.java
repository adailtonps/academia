package com.academia.exception;

import com.academia.dto.UsuarioResponseDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(UserNaoEncontradoException.class)
    public ResponseEntity<Map<String, String>> handleUserNaoEncontradoException(UserNaoEncontradoException ex)
    {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("mensagem",ex.getMessage()));
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<Map<String, String>>handleRegraNegocioException(RegraNegocioException ex){
        return ResponseEntity.badRequest().body(Map.of("mensagem",ex.getMessage()));
    }
    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeral(Exception ex){
        log.error("Erro interno não tratado:", ex);
        return ResponseEntity.status(500)
                .body(Map.of("mensagem","Erro interno no servidor!"));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<?> handleBadCredentialsException(BadCredentialsException ex){
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("mensagem","Email ou senha incorretos!"));
}}
