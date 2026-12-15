package br.inatel.chamados.config;

import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Conta de demonstração usada pelo botão "Entrar como visitante".
 * Tem perfil SOLICITANTE: pode abrir chamados, mas não administra nada.
 * A senha é pública por definição (aparece na tela de login).
 * Desligue com DEMO_ENABLED=false.
 */
@Component
public class ContaDemonstracao implements ApplicationRunner {

    static final String PERFIL = "SOLICITANTE";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean habilitada;
    private final String email;
    private final String senha;

    public ContaDemonstracao(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo.enabled:true}") boolean habilitada,
            @Value("${app.demo.email:visitante@chamados.com}") String email,
            @Value("${app.demo.password:visitante}") String senha) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.habilitada = habilitada;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!habilitada || usuarioRepository.findByEmail(email) != null) {
            return;
        }
        Usuario visitante = new Usuario();
        visitante.setNome("Visitante");
        visitante.setEmail(email);
        visitante.setSenha(passwordEncoder.encode(senha));
        visitante.setPerfil(PERFIL);
        usuarioRepository.save(visitante);
    }

    public boolean isHabilitada() {
        return habilitada;
    }

    public String getEmail() {
        return email;
    }

    public String getSenha() {
        return senha;
    }
}
