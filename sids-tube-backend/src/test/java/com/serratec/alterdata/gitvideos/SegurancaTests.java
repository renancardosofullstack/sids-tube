package com.serratec.alterdata.gitvideos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.serratec.alterdata.gitvideos.config.DataInitializer;
import com.serratec.alterdata.gitvideos.enums.Role;
import com.serratec.alterdata.gitvideos.model.Usuario;
import com.serratec.alterdata.gitvideos.repository.PasswordResetTokenRepository;
import com.serratec.alterdata.gitvideos.repository.UsuarioRepository;
import com.serratec.alterdata.gitvideos.service.EmailService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaTests {

    private record Conta(long id, String email, String token) {}

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private PasswordEncoder encoder;
    @Autowired private PasswordResetTokenRepository tokens;
    @MockitoBean private EmailService emailService;

    private Conta ana;
    private Conta bia;
    private String gestor;
    private long videoId;

    @BeforeEach
    void preparar() throws Exception {
        ana = novaConta();
        bia = novaConta();
        gestor = login("gestor@teste.local", "gestor-de-teste");
        videoId = id(enviar(post("/videos"), gestor,
                "{\"titulo\":\"Aula\",\"urlVideo\":\"https://youtu.be/abcdefghijk\"}")
                .andExpect(status().isCreated()));
    }

    @Test
    void recuperarSenhaNaoRevelaLinkNemSeAContaExiste() throws Exception {
        String existe = corpo(enviar(post("/auth/recuperar-senha"), null, "{\"email\":\"" + ana.email() + "\"}")
                .andExpect(status().isOk()));
        String naoExiste = corpo(enviar(post("/auth/recuperar-senha"), null, "{\"email\":\"x@nao.existe\"}")
                .andExpect(status().isOk()));

        assertThat(existe).isEqualTo(naoExiste).doesNotContain("token");
        verify(emailService).enviarEmail(eq(ana.email()), anyString(), contains("/resetar-senha?token="));
        verify(emailService, never()).enviarEmail(eq("x@nao.existe"), any(), any());
    }

    @Test
    void tokenDeRecuperacaoFuncionaUmaUnicaVez() throws Exception {
        enviar(post("/auth/recuperar-senha"), null, "{\"email\":\"" + ana.email() + "\"}");
        ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
        verify(emailService).enviarEmail(eq(ana.email()), anyString(), html.capture());
        String token = html.getValue().replaceAll("(?s).*token=([\\w-]+).*", "$1");
        assertThat(tokens.findAll()).noneMatch(t -> t.getToken().equals(token));
        String pedido = "{\"token\":\"" + token + "\",\"novaSenha\":\"nova-senha\"}";

        enviar(post("/auth/resetar-senha"), null, pedido).andExpect(status().isOk());
        assertThat(login(ana.email(), "nova-senha")).isNotBlank();
        enviar(post("/auth/resetar-senha"), null, pedido).andExpect(status().isBadRequest());
    }

    @Test
    void senhaPadraoAntigaNaoExiste() throws Exception {
        assertThat(usuarios.existsByEmail("contato@sidstube.com")).isFalse();
    }

    @Test
    void tokenAssinadoComAChaveAntigaERecusado() throws Exception {
        String forjado = Jwts.builder().setSubject("gestor@teste.local")
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor("uma_chave_muito_grande_e_segura_1234567890"
                        .getBytes(StandardCharsets.UTF_8)))
                .compact();
        enviar(get("/usuarios"), forjado, null).andExpect(status().isForbidden());
        enviar(get("/usuarios"), gestor, null).andExpect(status().isOk());
    }

    @Test
    void comentarioPertenceAQuemEstaLogado() throws Exception {
        ResultActions r = enviar(post("/comentarios/videos/" + videoId), ana.token(),
                "{\"usuarioId\":" + bia.id() + ",\"texto\":\"oi\"}").andExpect(status().isOk());
        r.andExpect(jsonPath("$.usuarioId").value(ana.id()));
        String url = "/comentarios/" + id(r);
        String novo = "{\"texto\":\"editado\"}";

        enviar(get(url), bia.token(), null).andExpect(status().isForbidden());
        enviar(put(url), bia.token(), novo).andExpect(status().isForbidden());
        enviar(delete(url), bia.token(), null).andExpect(status().isForbidden());
        enviar(get("/comentarios/usuario/" + ana.id()), bia.token(), null).andExpect(status().isForbidden());

        enviar(patch(url + "/aprovar"), gestor, null).andExpect(status().isNoContent());
        enviar(put(url), ana.token(), novo).andExpect(status().isOk())
                .andExpect(jsonPath("$.publico").value(false));
        enviar(delete(url), gestor, null).andExpect(status().isNoContent());
    }

    @Test
    void curtidaEHistoricoSaoDeQuemEstaLogado() throws Exception {
        enviar(post("/curtidas"), ana.token(), "{\"usuarioId\":" + bia.id() + ",\"videoId\":" + videoId + "}")
                .andExpect(status().isCreated());
        enviar(get("/curtidas/usuario/" + ana.id()), ana.token(), null).andExpect(jsonPath("$[0]").value(videoId));
        enviar(get("/curtidas/usuario/" + bia.id()), bia.token(), null).andExpect(jsonPath("$").isEmpty());
        enviar(get("/curtidas/usuario/" + ana.id()), bia.token(), null).andExpect(status().isForbidden());
        enviar(get("/curtidas/video/" + videoId + "/count"), bia.token(), null).andExpect(content().string("1"));

        enviar(get("/visualizacoes/usuario/" + ana.id()), ana.token(), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        enviar(post("/visualizacoes/" + ana.id() + "/" + videoId), bia.token(), null).andExpect(status().isForbidden());
        enviar(post("/visualizacoes/" + ana.id() + "/" + videoId), ana.token(), null).andExpect(status().isOk());
        enviar(get("/visualizacoes/usuario/" + ana.id()), bia.token(), null).andExpect(status().isForbidden());
        assertThat(corpo(enviar(get("/visualizacoes/usuario/" + ana.id()), ana.token(), null)))
                .contains("video").doesNotContain("senhaHash");
    }

    @Test
    void rotasDeGestorSaoFechadasParaUsuarioComum() throws Exception {
        for (String rota : new String[] {"/relatorios/engajamento", "/visualizacoes", "/curtidas",
                "/visualizacoes/video/" + videoId, "/usuarios", "/comentarios/pendentes"}) {
            enviar(get(rota), ana.token(), null).andExpect(status().isForbidden());
            enviar(get(rota), gestor, null).andExpect(status().isOk());
        }
    }

    @Test
    void videoComInteracoesPodeSerExcluido() throws Exception {
        enviar(post("/comentarios/videos/" + videoId), ana.token(), "{\"texto\":\"oi\"}");
        enviar(post("/curtidas"), ana.token(), "{\"videoId\":" + videoId + "}");
        enviar(post("/visualizacoes/" + ana.id() + "/" + videoId), ana.token(), null);

        enviar(get("/videos/" + videoId), null, null).andExpect(status().isOk());
        enviar(delete("/videos/" + videoId), ana.token(), null).andExpect(status().isForbidden());
        enviar(delete("/videos/" + videoId), gestor, null).andExpect(status().isNoContent());
        enviar(get("/videos/" + videoId), null, null).andExpect(status().isNotFound());
    }

    @Test
    void cadastroRepetidoOuInvalidoTemMensagemClara() throws Exception {
        enviar(post("/usuarios"), null, "{\"nome\":\"A\",\"email\":\"" + ana.email() + "\",\"senha\":\"12345678\"}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("E-mail já cadastrado"));
        enviar(post("/usuarios"), null, "{\"nome\":\"A\",\"email\":\"curta@teste.local\",\"senha\":\"123\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginBloqueiaDepoisDeMuitasTentativasSemAfetarOutrasContas() throws Exception {
        String errado = "{\"email\":\"" + ana.email() + "\",\"senha\":\"errada\"}";
        for (int i = 0; i < 10; i++) {
            enviar(post("/auth/login"), null, errado).andExpect(status().isUnauthorized());
        }
        enviar(post("/auth/login"), null, errado).andExpect(status().isTooManyRequests());
        enviar(post("/auth/login"), null, errado.replace("errada", "senha-teste")).andExpect(status().isTooManyRequests());
        assertThat(login(bia.email(), "senha-teste")).isNotBlank();
    }

    @Test
    void pedidosDeRecuperacaoRepetidosNaoEnchemACaixaDeEntrada() throws Exception {
        for (int i = 0; i < 6; i++) {
            enviar(post("/auth/recuperar-senha"), null, "{\"email\":\"" + ana.email() + "\"}").andExpect(status().isOk());
        }
        verify(emailService, times(3)).enviarEmail(eq(ana.email()), anyString(), anyString());
    }

    @Test
    void contaComSenhaPublicaEBloqueadaAteDefinirUmaNova() throws Exception {
        Usuario antigo = new Usuario();
        antigo.setNome("Administrador");
        antigo.setEmail("contato@sidstube.com");
        antigo.setSenhaHash(encoder.encode("123456"));
        antigo.setRole(Role.GESTOR);
        usuarios.save(antigo);
        try {
            DataInitializer inicializador = new DataInitializer();
            String padrao = "{\"email\":\"contato@sidstube.com\",\"senha\":\"123456\"}";

            inicializador.initUsers(usuarios, encoder, "", "").run();
            enviar(post("/auth/login"), null, padrao).andExpect(status().isUnauthorized());

            inicializador.initUsers(usuarios, encoder, "", "senha-nova-forte").run();
            enviar(post("/auth/login"), null, padrao).andExpect(status().isUnauthorized());
            assertThat(login("contato@sidstube.com", "senha-nova-forte")).isNotBlank();
        } finally {
            usuarios.delete(antigo);
        }
    }

    @Test
    void descricaoLongaESalvaEExcessoTemMensagemClara() throws Exception {
        String video = "{\"titulo\":\"x\",\"urlVideo\":\"https://youtu.be/abcdefghijk\",\"descricao\":\"%s\"}";
        enviar(post("/videos"), gestor, video.formatted("a".repeat(5000)))
                .andExpect(status().isCreated());
        enviar(post("/videos"), gestor, video.formatted("a".repeat(5001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A descrição pode ter até 5000 caracteres."));
    }

    @Test
    void linkDeVideoPerigosoERecusado() throws Exception {
        enviar(post("/videos"), gestor, "{\"titulo\":\"x\",\"urlVideo\":\"javascript:alert(1)\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void outrosSitesNaoPodemChamarAApi() throws Exception {
        mvc.perform(get("/videos").header("Origin", "https://site-malicioso.example")).andExpect(status().isForbidden());
        mvc.perform(get("/videos").header("Origin", "http://localhost:5173")).andExpect(status().isOk())
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    @Test
    void documentacaoDaApiAbre() throws Exception {
        enviar(get("/v3/api-docs"), null, null).andExpect(status().isOk());
    }

    private Conta novaConta() throws Exception {
        String email = UUID.randomUUID() + "@teste.local";
        long id = id(enviar(post("/usuarios"), null,
                "{\"nome\":\"Teste\",\"email\":\"" + email + "\",\"senha\":\"senha-teste\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ALUNO")));
        return new Conta(id, email, login(email, "senha-teste"));
    }

    private String login(String email, String senha) throws Exception {
        return JsonPath.read(corpo(enviar(post("/auth/login"), null,
                "{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}").andExpect(status().isOk())), "$.token");
    }

    private ResultActions enviar(MockHttpServletRequestBuilder req, String token, String json) throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (json != null) req.contentType(MediaType.APPLICATION_JSON).content(json);
        return mvc.perform(req);
    }

    private static String corpo(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static long id(ResultActions r) throws Exception {
        return ((Number) JsonPath.read(corpo(r), "$.id")).longValue();
    }
}
