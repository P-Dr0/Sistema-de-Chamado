package br.inatel.chamados.config;

import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

/**
 * Cria a conta administrativa inicial somente quando ela ainda não existe.
 * Sem senha configurada (ADMIN_PASSWORD), gera uma senha aleatória e a exibe no log,
 * para que nenhuma senha fixa fique publicada no código.
 */
@Component
public class AdministradorInicializador implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdministradorInicializador.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String senha;
    private final String nome;

    public AdministradorInicializador(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email:admin@chamados.com}") String email,
            @Value("${app.admin.password:}") String senha,
            @Value("${app.admin.name:Administrador}") String nome) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.senha = senha;
        this.nome = nome;
    }

    @Override
    public void run(ApplicationArguments args) {
        String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.findByEmail(emailNormalizado) != null) {
            return;
        }

        String senhaInicial = senha;
        if (senhaInicial == null || senhaInicial.isBlank()) {
            senhaInicial = gerarSenhaAleatoria();
            log.warn("ADMIN_PASSWORD não configurada. Senha gerada para {}: {}", emailNormalizado, senhaInicial);
        }

        Usuario administrador = new Usuario();
        administrador.setNome(nome);
        administrador.setEmail(emailNormalizado);
        administrador.setSenha(passwordEncoder.encode(senhaInicial));
        administrador.setPerfil("ADMIN");
        usuarioRepository.save(administrador);
    }

    static String gerarSenhaAleatoria() {
        byte[] bytes = new byte[18];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
