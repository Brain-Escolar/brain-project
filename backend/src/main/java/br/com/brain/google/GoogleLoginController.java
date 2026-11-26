package br.com.brain.google;

import br.com.brain.infra.multitenancy.TenantContext;
import br.com.brain.escola.EscolaService;
import br.com.brain.autenticacao.TokenService;
import br.com.brain.infra.google.LoginGoogleService;
import br.com.brain.autenticacao.DadosAutenticacao;
import br.com.brain.autenticacao.DadosAutenticacaoRepository;
import br.com.brain.autenticacao.dto.AccessTokenDto;
import br.com.brain.exception.ErrosSistema;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/login/google")
public class GoogleLoginController {

    private final LoginGoogleService loginGoogleService;
    private final DadosAutenticacaoRepository usuarioRepository;
    private final TokenService tokenService;
    private final EscolaService escolaService;

    public GoogleLoginController(LoginGoogleService loginGoogleService, DadosAutenticacaoRepository usuarioRepository,
            TokenService tokenService, EscolaService escolaService) {
        this.loginGoogleService = loginGoogleService;
        this.usuarioRepository = usuarioRepository;
        this.tokenService = tokenService;
        this.escolaService = escolaService;
    }

    @GetMapping
    public ResponseEntity<Void> redirecionarGoogle(@RequestParam String codigoEscola) {
        var url = loginGoogleService.gerarUrl(codigoEscola);

        var headers = new HttpHeaders();
        headers.setLocation(URI.create(url));

        return new ResponseEntity<>(headers, HttpStatus.FOUND);
    }

    @GetMapping("/autorizado")
    public ResponseEntity<AccessTokenDto> autenticarUsuarioOAuth(@RequestParam String code, @RequestParam String state) {
        var tenantId = escolaService.buscarSchemaPorCodigo(state);
        TenantContext.setTenantId(tenantId);

        var oAuth = loginGoogleService.obterOAuthGoogle(code);
        var email = loginGoogleService.obterEmail(oAuth);

        var usuario = usuarioRepository.findByEmailIgnoreCaseAndVerificadoTrue(email)
                .orElseThrow();
        // O Google não passa pelo AuthenticationManager, que recusaria o desativado (D54).
        if (!usuario.podeEntrar()) {
            throw new ErrosSistema.LoginDesativadoException();
        }
        loginGoogleService.salvarGoogleAccessToken(oAuth, usuario);
        loginGoogleService.registrarAcesso(usuario);
        var authentication = new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);

        String tokenAcesso = tokenService.gerarAutenticationToken((DadosAutenticacao) authentication.getPrincipal(), tenantId);
        String refreshToken = tokenService.gerarRefreshToken((DadosAutenticacao) authentication.getPrincipal(), tenantId);

        return ResponseEntity.ok(new AccessTokenDto(tokenAcesso, refreshToken));
    }
}
