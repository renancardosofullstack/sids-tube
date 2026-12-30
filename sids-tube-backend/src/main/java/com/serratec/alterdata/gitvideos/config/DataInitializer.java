package com.serratec.alterdata.gitvideos.config;

import com.serratec.alterdata.gitvideos.enums.Role;
import com.serratec.alterdata.gitvideos.model.Usuario;
import com.serratec.alterdata.gitvideos.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    // Conta criada pelas versões antigas, com senha publicada no repositório
    private static final String EMAIL_ANTIGO = "contato@sidstube.com";
    private static final String SENHA_ANTIGA = "123456";
    // Não é um hash válido, portanto nenhuma senha confere com ele
    private static final String BLOQUEADA = "bloqueada";
    private static final int TAMANHO_MINIMO = 8;

    @Bean
    public CommandLineRunner initUsers(
            UsuarioRepository usuarioRepository,
            PasswordEncoder encoder,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminSenha
    ) {
        return args -> {
            boolean senhaValida = adminSenha.length() >= TAMANHO_MINIMO;

            if (!adminSenha.isEmpty() && !senhaValida) {
                log.warn("ADMIN_PASSWORD ignorada: use pelo menos {} caracteres", TAMANHO_MINIMO);
            }

            // Troca a senha pública da conta antiga
            usuarioRepository.findByEmail(EMAIL_ANTIGO)
                    .filter(u -> BLOQUEADA.equals(u.getSenhaHash())
                            || encoder.matches(SENHA_ANTIGA, u.getSenhaHash()))
                    .ifPresent(u -> {
                        if (senhaValida) {
                            u.setSenhaHash(encoder.encode(adminSenha));
                            log.info("Senha padrão da conta de gestor antiga foi substituída");
                        } else {
                            u.setSenhaHash(BLOQUEADA);
                            log.error("A conta {} usava a senha padrão, que é pública, e foi bloqueada. "
                                    + "Defina ADMIN_PASSWORD e reinicie para liberar.", EMAIL_ANTIGO);
                        }
                        usuarioRepository.save(u);
                    });

            // Cria o gestor inicial somente quando configurado
            if (senhaValida && !adminEmail.isBlank()
                    && !usuarioRepository.existsByEmail(adminEmail)) {
                Usuario gestor = new Usuario();
                gestor.setNome("Administrador");
                gestor.setEmail(adminEmail);
                gestor.setSenhaHash(encoder.encode(adminSenha));
                gestor.setRole(Role.GESTOR);
                usuarioRepository.save(gestor);
                log.info("Conta de gestor inicial criada");
            }
        };
    }
}
