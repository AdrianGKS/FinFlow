package br.com.api.exceptions;

import br.com.api.exception.ConflitoException;
import br.com.api.exception.GlobalExceptionHandler;
import br.com.api.exception.RegraDeNegocioException;
import br.com.api.exception.RecursoNaoEncontradoException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ErrorTestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void recursoNaoEncontradoRetornaProblemDetail404() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/resource-not-found"))
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.detail").value("Usuário não encontrado: 42"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value("/test/not-found"));
    }

    @Test
    void conflitoRetornaProblemDetail409() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/conflict"))
                .andExpect(jsonPath("$.title").value("Conflito de dados"));
    }

    @Test
    void regraDeNegocioRetornaProblemDetail422() throws Exception {
        mockMvc.perform(get("/test/business-rule"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/business-rule"))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.detail").value("Saldo insuficiente"));
    }

    @Test
    void validacaoRetornaListaDeCamposInvalidos() throws Exception {
        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/validation-error"))
                .andExpect(jsonPath("$.title").value("Erro de validação"))
                .andExpect(jsonPath("$.errors[0].campo").value("nome"))
                .andExpect(jsonPath("$.errors[0].mensagem").value("não pode ser vazio"));
    }

    @Test
    void corpoJsonMalformadoRetornaProblemDetail400() throws Exception {
        mockMvc.perform(post("/test/malformed")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/malformed-request"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void parametroAusenteRetornaProblemDetail400() throws Exception {
        mockMvc.perform(get("/test/missing-param"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/missing-parameter"))
                .andExpect(jsonPath("$.detail").value("O parâmetro obrigatório 'codigo' não foi informado."));
    }

    @Test
    void parametroComTipoInvalidoRetornaProblemDetail400() throws Exception {
        mockMvc.perform(get("/test/type/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/invalid-parameter"))
                .andExpect(jsonPath("$.detail").value("O parâmetro 'id' possui um valor inválido."));
    }

    @Test
    void violacaoDeIntegridadeRetornaProblemDetail409() throws Exception {
        mockMvc.perform(get("/test/data-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/data-integrity-violation"))
                .andExpect(jsonPath("$.title").value("Violação de integridade"));
    }

    @Test
    void falhaDeAutenticacaoRetornaProblemDetail401() throws Exception {
        mockMvc.perform(get("/test/unauthorized"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/unauthorized"))
                .andExpect(jsonPath("$.title").value("Não autenticado"));
    }

    @Test
    void acessoNegadoRetornaProblemDetail403() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/access-denied"))
                .andExpect(jsonPath("$.title").value("Acesso negado"));
    }

    @Test
    void erroInesperadoRetornaProblemDetail500() throws Exception {
        mockMvc.perform(get("/test/internal-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.type").value("https://finflow.api/errors/internal-error"))
                .andExpect(jsonPath("$.title").value("Erro interno do servidor"));
    }

    @RestController
    static class ErrorTestController {

        @GetMapping("/test/not-found")
        void notFound() {
            throw new RecursoNaoEncontradoException("Usuário não encontrado: 42");
        }

        @GetMapping("/test/conflict")
        void conflict() {
            throw new ConflitoException("Registro duplicado");
        }

        @GetMapping("/test/business-rule")
        void businessRule() {
            throw new RegraDeNegocioException("Saldo insuficiente");
        }

        @PostMapping("/test/validation")
        void validation(@Valid @RequestBody ValidationRequest request) {
        }

        @PostMapping("/test/malformed")
        void malformed(@RequestBody ValidationRequest request) {
        }

        @GetMapping("/test/missing-param")
        void missingParam(@RequestParam String codigo) {
        }

        @GetMapping("/test/type/{id}")
        void typeMismatch(@PathVariable Integer id) {
        }

        @GetMapping("/test/data-integrity")
        void dataIntegrity() {
            throw new DataIntegrityViolationException("duplicidade", new SQLException("registro duplicado"));
        }

        @GetMapping("/test/unauthorized")
        void unauthorized() {
            throw new BadCredentialsException("credenciais inválidas");
        }

        @GetMapping("/test/forbidden")
        void forbidden() {
            throw new AccessDeniedException("sem permissão");
        }

        @GetMapping("/test/internal-error")
        void internalError() {
            throw new IllegalStateException("falha inesperada");
        }
    }

    record ValidationRequest(@NotBlank(message = "não pode ser vazio") String nome) {
    }
}
