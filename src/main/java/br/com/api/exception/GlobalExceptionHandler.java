package br.com.api.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String ERROR_TYPE_BASE = "https://finflow.api/errors/";

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ProblemDetail handleResourceNotFound(RecursoNaoEncontradoException ex, HttpServletRequest request) {
        return problem(
                HttpStatus.NOT_FOUND,
                "Recurso não encontrado",
                ex.getMessage(),
                "resource-not-found",
                request
        );
    }

    @ExceptionHandler(ConflitoException.class)
    public ProblemDetail handleConflict(ConflitoException ex, HttpServletRequest request) {
        return problem(
                HttpStatus.CONFLICT,
                "Conflito de dados",
                ex.getMessage(),
                "conflict",
                request
        );
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    public ProblemDetail handleBusiness(RegraDeNegocioException ex, HttpServletRequest request) {
        return problem(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "Regra de negócio violada",
                ex.getMessage(),
                "business-rule",
                request
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        ProblemDetail problem = problem(
                HttpStatus.BAD_REQUEST,
                "Erro de validação",
                "Um ou mais campos estão inválidos.",
                "validation-error",
                request
        );

        List<CampoInvalido> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new CampoInvalido(
                        error.getField(),
                        Objects.requireNonNullElse(error.getDefaultMessage(), "Valor inválido")
                ))
                .toList();

        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleMessageNotReadable(HttpServletRequest request) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Requisição malformada",
                "O corpo da requisição está inválido ou contém tipos de dados incompatíveis.",
                "malformed-request",
                request
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String detail = String.format("O parâmetro '%s' possui um valor inválido.", ex.getName());
        return problem(
                HttpStatus.BAD_REQUEST,
                "Parâmetro inválido",
                detail,
                "invalid-parameter",
                request
        );
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail handleMissingParam(MissingServletRequestParameterException ex, HttpServletRequest request) {
        String detail = String.format("O parâmetro obrigatório '%s' não foi informado.", ex.getParameterName());
        return problem(
                HttpStatus.BAD_REQUEST,
                "Parâmetro obrigatório ausente",
                detail,
                "missing-parameter",
                request
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Violação de integridade em {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return problem(
                HttpStatus.CONFLICT,
                "Violação de integridade",
                "Não foi possível concluir a operação devido a uma restrição de integridade dos dados.",
                "data-integrity-violation",
                request
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(HttpServletRequest request) {
        return problem(
                HttpStatus.UNAUTHORIZED,
                "Não autenticado",
                "Falha na autenticação. Verifique suas credenciais ou token de acesso.",
                "unauthorized",
                request
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(HttpServletRequest request) {
        return problem(
                HttpStatus.FORBIDDEN,
                "Acesso negado",
                "Você não tem permissão para acessar este recurso.",
                "access-denied",
                request
        );
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Erro interno inesperado em {}", request.getRequestURI(), ex);
        return problem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno do servidor",
                "Ocorreu um erro inesperado. Tente novamente mais tarde.",
                "internal-error",
                request
        );
    }

    private ProblemDetail problem(
            HttpStatus status, String title, String detail,
            String errorSlug, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create(ERROR_TYPE_BASE + errorSlug));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", OffsetDateTime.now());
        return problem;
    }
}
