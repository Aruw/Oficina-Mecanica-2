package com.aruw.oficina.adapter.in.web;

import com.aruw.oficina.adapter.in.web.webhook.AssinaturaInvalidaException;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.domain.estoque.EstoqueInsuficienteException;
import com.aruw.oficina.domain.ordemservico.OrcamentoJaDecididoException;
import com.aruw.oficina.domain.ordemservico.TransicaoStatusInvalidaException;
import com.aruw.oficina.domain.shared.DomainException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ProblemDetail naoEncontrado(RecursoNaoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, "Recurso não encontrado", e.getMessage());
    }

    @ExceptionHandler(TransicaoStatusInvalidaException.class)
    ProblemDetail statusNaoPermite(TransicaoStatusInvalidaException e) {
        return conflito("STATUS_NAO_PERMITE", "Conflito com o estado atual", e.getMessage());
    }

    @ExceptionHandler(OrcamentoJaDecididoException.class)
    ProblemDetail orcamentoJaDecidido(OrcamentoJaDecididoException e) {
        return conflito("ORCAMENTO_JA_DECIDIDO", "Orçamento já decidido", e.getMessage());
    }

    @ExceptionHandler(EstoqueInsuficienteException.class)
    ProblemDetail estoqueInsuficiente(EstoqueInsuficienteException e) {
        return conflito("ESTOQUE_INSUFICIENTE", "Estoque insuficiente", e.getMessage());
    }

    @ExceptionHandler(DomainException.class)
    ProblemDetail regraDeNegocio(DomainException e) {
        return problema(HttpStatus.UNPROCESSABLE_ENTITY, "Regra de negócio violada", e.getMessage());
    }

    @ExceptionHandler(ConcurrencyFailureException.class)
    ProblemDetail concorrencia() {
        return conflito("ALTERACAO_CONCORRENTE", "Alteração concorrente",
                "O registro foi alterado por outra operação. Recarregue e tente novamente.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validacao(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
        ProblemDetail pd = problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "Um ou mais campos são inválidos");
        pd.setProperty("campos", campos);
        return pd;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ProblemDetail validacaoParametros(ConstraintViolationException e) {
        return problema(HttpStatus.BAD_REQUEST, "Dados inválidos", e.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ProblemDetail requisicaoMalFormada() {
        return problema(HttpStatus.BAD_REQUEST, "Requisição mal formada", "Corpo ou parâmetros da requisição inválidos");
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail credenciais(BadCredentialsException e) {
        return problema(HttpStatus.UNAUTHORIZED, "Não autenticado", e.getMessage());
    }

    @ExceptionHandler(AssinaturaInvalidaException.class)
    ProblemDetail assinaturaInvalida(AssinaturaInvalidaException e) {
        return problema(HttpStatus.UNAUTHORIZED, "Assinatura inválida", e.getMessage());
    }

    @ExceptionHandler(ErrorResponseException.class)
    ProblemDetail erroHttp(ErrorResponseException e) {
        return e.getBody();
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ProblemDetail rotaInexistente() {
        return problema(HttpStatus.NOT_FOUND, "Recurso não encontrado", "A rota informada não existe");
    }

    @ExceptionHandler({HttpRequestMethodNotSupportedException.class, HttpMediaTypeNotSupportedException.class,
            MissingServletRequestParameterException.class})
    ProblemDetail erroServlet(ErrorResponse e) {
        return e.getBody();
    }

    /** Define o tipo da resposta porque o cliente não aceita JSON: sem isso o próprio erro não poderia ser escrito. */
    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    ResponseEntity<ProblemDetail> formatoNaoDisponivel() {
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema(HttpStatus.NOT_ACCEPTABLE, "Formato não disponível", "A API responde apenas em JSON"));
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail erroInesperado(Exception e) {
        log.error("Erro inesperado", e);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno", "Ocorreu um erro inesperado");
    }

    /** O campo "codigo" permite a sistemas externos distinguir os motivos de um 409 sem interpretar o texto. */
    private static ProblemDetail conflito(String codigo, String titulo, String detalhe) {
        ProblemDetail pd = problema(HttpStatus.CONFLICT, titulo, detalhe);
        pd.setProperty("codigo", codigo);
        return pd;
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detalhe);
        pd.setTitle(titulo);
        return pd;
    }
}
