package br.com.brain.infra.security;

import br.com.brain.autenticacao.DadosAutenticacaoRepository;
import br.com.brain.exception.ApiError;
import br.com.brain.exception.ErrosSistema;
import br.com.brain.infra.multitenancy.TenantContext;
import br.com.brain.autenticacao.TokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class SecurityFilter extends OncePerRequestFilter {

    private final TokenService tokenService;

    private final DadosAutenticacaoRepository repository;

    // Mapper do Spring (Jackson 3): ja serializa java.time, como o Instant do ApiError.
    private final JsonMapper jsonMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            var tokenJWT = recuperarToken(request);

            if (tokenJWT != null) {
                var tenantId = tokenService.getTenantId(tokenJWT);
                TenantContext.setTenantId(tenantId);

                var subject = tokenService.getSubject(tokenJWT);
                var usuario = repository.findByEmailIgnoreCaseAndVerificadoTrue(subject)
                        .orElseThrow(() -> new ErrosSistema.TokenInvalidoOuExpiradoException(
                                "Token inválido ou expirado"));
                // A desativação vale na hora, e não quando o token vencer (D54).
                if (!usuario.podeEntrar()) {
                    throw new ErrosSistema.LoginDesativadoException();
                }

                var authentication = new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }

            filterChain.doFilter(request, response);
        } catch (ErrosSistema.TokenInvalidoOuExpiradoException ex) {
            responderErro(response, HttpServletResponse.SC_UNAUTHORIZED, "TOKEN_INVALIDO_OU_EXPIRADO",
                    ex.getMessage(), request.getRequestURI());
        } catch (ErrosSistema.LoginDesativadoException ex) {
            responderErro(response, HttpServletResponse.SC_UNAUTHORIZED, ErrosSistema.LoginDesativadoException.CODIGO,
                    ex.getMessage(), request.getRequestURI());
        } finally {
            TenantContext.clear();
        }
    }

    private void responderErro(HttpServletResponse response, int status, String codigo, String mensagem,
            String path) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(jsonMapper.writeValueAsString(ApiError.of(codigo, mensagem, path)));
    }

    private String recuperarToken(HttpServletRequest request) {
        var authorizationHeader = request.getHeader("Authorization");

        if (authorizationHeader != null) {
            return authorizationHeader.replace("Bearer ", "");
        }

        return null;
    }
}
