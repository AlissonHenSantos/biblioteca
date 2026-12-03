package com.ifbiblioteca.demo.comum;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Formato unico {status, erro} (RNF11). */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static ResponseEntity<ErroResposta> resposta(HttpStatus status, String erro) {
        return ResponseEntity.status(status).body(new ErroResposta(status.value(), erro));
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErroResposta> api(ApiException e) {
        return resposta(e.getStatus(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErroResposta> validacao(MethodArgumentNotValidException e) {
        var fe = e.getBindingResult().getFieldError();
        String msg = fe != null ? fe.getField() + ": " + fe.getDefaultMessage() : "Dados inválidos.";
        return resposta(HttpStatus.BAD_REQUEST, msg);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ErroResposta> validacaoParametro(HandlerMethodValidationException e) {
        return resposta(HttpStatus.BAD_REQUEST, "Parâmetros inválidos.");
    }

    @ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class })
    ResponseEntity<ErroResposta> requisicaoInvalida(Exception e) {
        return resposta(HttpStatus.BAD_REQUEST, "Requisição inválida: verifique os campos e parâmetros enviados.");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErroResposta> naoEncontrado(NoResourceFoundException e) {
        return resposta(HttpStatus.NOT_FOUND, "Recurso não encontrado.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErroResposta> metodo(HttpRequestMethodNotSupportedException e) {
        return resposta(HttpStatus.METHOD_NOT_ALLOWED, "Método não suportado para este recurso.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErroResposta> negado(AccessDeniedException e) {
        return resposta(HttpStatus.FORBIDDEN, "Seu perfil não tem acesso a esta ação.");
    }

    @ExceptionHandler({ DataIntegrityViolationException.class, OptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class })
    ResponseEntity<ErroResposta> conflito(Exception e) {
        log.info("Conflito de concorrência/integridade: {}", e.getClass().getSimpleName());
        return resposta(HttpStatus.CONFLICT, "A operação conflita com o estado atual dos dados. Tente novamente.");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErroResposta> geral(Exception e) {
        log.error("Erro não tratado", e);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno.");
    }
}
