package br.com.api.controller;

import br.com.api.domain.enums.TipoCategoria;
import br.com.api.dto.categoria.CategoriaRequest;
import br.com.api.dto.categoria.CategoriaResponse;
import br.com.api.exception.GlobalExceptionHandler;
import br.com.api.security.JwtService;
import br.com.api.security.SecurityConfig;
import br.com.api.service.CategoriaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = CategoriaController.class)
@Import({SecurityConfig.class, JwtService.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
        "api.security.jwt.secret=chave-secreta-de-teste-com-mais-de-32-bytes-para-hs256",
        "api.security.jwt.expiration-ms=3600000",
        "api.security.jwt.issuer=https://finflow.api"
})
class CategoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private CategoriaService categoriaService;

    @Test
    void deveListarCategoriasFiltradasPeloTipoDoUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        CategoriaResponse categoria = categoria(TipoCategoria.RECEITA);
        when(categoriaService.listar(usuarioId, TipoCategoria.RECEITA)).thenReturn(List.of(categoria));

        mockMvc.perform(get("/api/categorias")
                        .param("tipo", "RECEITA")
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Salário"))
                .andExpect(jsonPath("$[0].tipo").value("RECEITA"));

        verify(categoriaService).listar(usuarioId, TipoCategoria.RECEITA);
    }

    @Test
    void deveCriarCategoriaParaUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        CategoriaResponse categoria = categoria(TipoCategoria.DESPESA);
        when(categoriaService.criar(eq(usuarioId), any(CategoriaRequest.class))).thenReturn(categoria);

        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", bearer(usuarioId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Moradia",
                                  "tipo": "DESPESA",
                                  "icone": "home",
                                  "cor": "#F97316"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(categoria.id().toString()));
    }

    @Test
    void deveAtualizarCategoriaDoUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID categoriaId = UUID.randomUUID();
        when(categoriaService.atualizar(eq(usuarioId), eq(categoriaId), any(CategoriaRequest.class)))
                .thenReturn(categoria(TipoCategoria.DESPESA));

        mockMvc.perform(put("/api/categorias/{id}", categoriaId)
                        .header("Authorization", bearer(usuarioId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Moradia",
                                  "tipo": "DESPESA"
                                }
                                """))
                .andExpect(status().isOk());

        verify(categoriaService).atualizar(eq(usuarioId), eq(categoriaId), any(CategoriaRequest.class));
    }

    @Test
    void deveDesativarCategoriaEretornar204() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID categoriaId = UUID.randomUUID();

        mockMvc.perform(delete("/api/categorias/{id}", categoriaId)
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(categoriaService).excluir(usuarioId, categoriaId);
    }

    private String bearer(UUID usuarioId) {
        return "Bearer " + jwtService.generateToken(usuarioId, "usuario@finflow.com", "Usuário");
    }

    private CategoriaResponse categoria(TipoCategoria tipo) {
        return new CategoriaResponse(
                UUID.randomUUID(),
                tipo == TipoCategoria.RECEITA ? "Salário" : "Moradia",
                tipo,
                null,
                null,
                true,
                OffsetDateTime.now()
        );
    }
}
