package com.serratec.alterdata.gitvideos.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.HtmlUtils;

import com.serratec.alterdata.gitvideos.model.PasswordResetToken;
import com.serratec.alterdata.gitvideos.model.Usuario;
import com.serratec.alterdata.gitvideos.repository.PasswordResetTokenRepository;
import com.serratec.alterdata.gitvideos.repository.UsuarioRepository;
import com.serratec.alterdata.gitvideos.security.RegraSenha;

@Service
public class PasswordResetService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    // 🔥 pega do application.properties:
    // app.frontend.host=http://localhost:3001
    @Value("${app.frontend.host}")
    private String frontendUrl;

    // ============================================================
    // 1️⃣ Gerar token e enviar por email
    // ============================================================
    @Transactional
    public void criarToken(String email) {

        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
        if (usuario == null) {
            return;
        }

        // Só o link mais recente continua valendo
        tokenRepository.deleteByUsuario(usuario);

        // O banco guarda só o hash: quem ler a tabela não consegue usar o link
        String token = UUID.randomUUID().toString();

        PasswordResetToken entity = new PasswordResetToken();
        entity.setUsuario(usuario);
        entity.setToken(hash(token));
        entity.setExpiracao(LocalDateTime.now().plusHours(1));

        tokenRepository.save(entity);

        // =====================================================
        // 🔥 agora monta link dinâmico
        // =====================================================
        String link = frontendUrl + "/resetar-senha?token=" + token;

        String html = """
                <h2>Recuperação de Senha - GitVideos</h2>
                <p>Olá, %s!</p>

                <p>Você solicitou a recuperação de senha.</p>

                <p>Clique no botão abaixo para redefinir sua senha:</p>

                <p>
                    <a href="%s" style="
                        background-color:#007bff;
                        color:white;
                        padding:10px 16px;
                        text-decoration:none;
                        border-radius:5px;
                        font-weight:bold;">
                        Resetar Senha
                    </a>
                </p>

                <br>
                <p> Este link expira em 1 hora.</p>
                <p>Se você não fez essa solicitação, ignore este email.</p>
                """.formatted(HtmlUtils.htmlEscape(String.valueOf(usuario.getNome())), link);

        emailService.enviarEmail(
                usuario.getEmail(),
                "Recuperação de senha - GitVideos",
                html
        );
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // ============================================================
    // 2️⃣ Resetar senha
    // ============================================================
    @Transactional
    public void resetarSenha(String token, String novaSenha) {

        RegraSenha.validar(novaSenha);

        PasswordResetToken entity = tokenRepository.findByToken(hash(String.valueOf(token)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este link é inválido ou já expirou. Peça um novo link para redefinir a senha."));

        if (entity.expirado()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este link é inválido ou já expirou. Peça um novo link para redefinir a senha.");
        }

        Usuario usuario = entity.getUsuario();

        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        usuarioRepository.save(usuario);

        tokenRepository.deleteByUsuario(usuario);
    }
}
