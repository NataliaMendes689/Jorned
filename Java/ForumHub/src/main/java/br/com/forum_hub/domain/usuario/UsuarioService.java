package br.com.forum_hub.domain.usuario;

import br.com.forum_hub.domain.perfil.DadosPerfil;
import br.com.forum_hub.domain.perfil.PerfilNome;
import br.com.forum_hub.domain.perfil.PerfilRepository;
import br.com.forum_hub.infra.email.EmailService;
import br.com.forum_hub.infra.exception.RegraDeNegocioException;
import br.com.forum_hub.infra.seguranca.HierarquiaService;
import br.com.forum_hub.infra.seguranca.otp.OtpEmailService;
import br.com.forum_hub.infra.seguranca.totp.TotpService;
import jakarta.transaction.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UsuarioService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final PerfilRepository perfilRepository;
    private final HierarquiaService hierarquiaService;
    private final TotpService totpService;
    private final OtpEmailService otpEmailService;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, EmailService emailService, PerfilRepository perfilRepository, HierarquiaService hierarquiaService, TotpService totpService, OtpEmailService otpEmailService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.perfilRepository = perfilRepository;
        this.hierarquiaService = hierarquiaService;
        this.totpService = totpService;
        this.otpEmailService = otpEmailService;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return usuarioRepository.findByEmailIgnoreCaseAndVerificadoTrueAndAtivoTrue(username)
                .orElseThrow(() -> new UsernameNotFoundException("O usuário não foi encontrado!"));
    }

    @Transactional
    public Usuario cadastrar(DadosCadastroUsuario dados) {
        var senhaCriptografada = passwordEncoder.encode(dados.senha());

        var perfil = perfilRepository.findByNome(PerfilNome.ESTUDANTE);
        var usuario = new Usuario(dados, senhaCriptografada, perfil);

        emailService.enviarEmailVerificacao(usuario);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public void verificarEmail(String codigo) {
        var usuario = usuarioRepository.findByToken(codigo).orElseThrow();
        usuario.verificar();
    }

    public Usuario buscarPeloNomeUsuario(String nomeUsuario) {
        return usuarioRepository.findByNomeUsuarioIgnoreCaseAndVerificadoTrueAndAtivoTrue(nomeUsuario).orElseThrow(
                () -> new RegraDeNegocioException("Usuário não encontrado!"));
    }

    @Transactional
    public Usuario editarPerfil(Usuario usuario, DadosEdicaoUsuario dados) {
        return usuario.alterarDados(dados);
    }

    @Transactional
    public void alterarSenha(DadosAlteracaoSenha dados, Usuario logado) {
        if(!passwordEncoder.matches(dados.senhaAtual(), logado.getPassword())){
            throw new RegraDeNegocioException("Senha digitada não confere com senha atual!");
        }

        if(!dados.novaSenha().equals(dados.novaSenhaConfirmacao())){
            throw new RegraDeNegocioException("Senha e confirmação não conferem!");
        }

        String senhaCriptografada = passwordEncoder.encode(dados.novaSenha());
        logado.alterarSenha(senhaCriptografada);
    }

    @Transactional
    public void desativarUsuario(Long id, Usuario logado) {
        var usuario = usuarioRepository.findById(id).orElseThrow();

        if(hierarquiaService.usuarioNaoTemPermissoes(logado, usuario, "ROLE_ADMIN"))
            throw new AccessDeniedException("Não é possivel realizar essa operação!");

        usuario.desativar();
    }

    @Transactional
    public Usuario adicionarPerfil(Long id, DadosPerfil dados) {
        var usuario = usuarioRepository.findById(id).orElseThrow();
        var perfil = perfilRepository.findByNome(dados.perfilNome());
        usuario.adicionarPerfil(perfil);
        return usuario;
    }

    @Transactional
    public void reativarUsuario(Long id) {
        var usuario = usuarioRepository.findById(id).orElseThrow();
        usuario.reativar();
    }

    @Transactional
    public String gerarQrCode(Usuario logado) {
        return configurarA2f(TipoA2F.TOTP, logado);
    }

    @Transactional
    public String configurarA2f(TipoA2F tipo, Usuario logado) {
        var usuario = recarregarUsuario(logado);
        if (usuario.isA2fAtiva()) {
            throw new RegraDeNegocioException("Sua autenticação de dois fatores já está ativada!");
        }

        TipoA2F metodo = (tipo != null) ? tipo : TipoA2F.TOTP;
        if (metodo == TipoA2F.EMAIL) {
            usuario.definirTipoA2f(TipoA2F.EMAIL);
            String codigo = otpEmailService.gerarCodigo();
            usuario.registrarCodigoOtpEmail(codigo, otpEmailService.calcularExpiracao());
            usuarioRepository.save(usuario);
            emailService.enviarEmailCodigoA2f(usuario, codigo);
            return "Código de verificação enviado para o e-mail cadastrado.";
        }

        var secret = totpService.gerarSecret();
        usuario.gerarSecret(secret);
        usuarioRepository.save(usuario);
        return totpService.gerarQrCode(usuario);
    }

    @Transactional
    public void ativarA2f(String codigo, Usuario logado) {
        ativarA2f(codigo, null, logado);
    }

    @Transactional
    public void ativarA2f(String codigo, TipoA2F tipo, Usuario logado) {
        var usuario = recarregarUsuario(logado);
        if (usuario.isA2fAtiva()) {
            throw new RegraDeNegocioException("Sua autenticação de dois fatores já está ativada!");
        }

        TipoA2F metodo = (tipo != null)
                ? tipo
                : (usuario.getTipoA2f() != null ? usuario.getTipoA2f() : TipoA2F.TOTP);

        if (metodo == TipoA2F.EMAIL) {
            if (!otpEmailService.verificarCodigo(codigo, usuario)) {
                throw new RegraDeNegocioException("Código inválido ou expirado!");
            }
            usuario.ativarA2f(TipoA2F.EMAIL);
        } else {
            if (usuario.getSecret() == null) {
                throw new RegraDeNegocioException("Configure o autenticador antes de ativar o A2F!");
            }
            var codigoValido = totpService.verificarCodigo(codigo, usuario);
            if (!codigoValido) {
                throw new RegraDeNegocioException("Código inválido!");
            }
            usuario.ativarA2f(TipoA2F.TOTP);
        }

        usuarioRepository.save(usuario);
    }

    private Usuario recarregarUsuario(Usuario logado) {
        if (logado.getId() != null) {
            return usuarioRepository.findById(logado.getId()).orElse(logado);
        }
        return logado;
    }
}
