package com.growtask.filter;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.growtask.model.User;
import com.growtask.servlet.OAuthCallbackServlet;

/**
 * Filtro de autenticação para proteger páginas restritas.
 * 
 * <p>
 * Este filtro intercepta todas as requisições e verifica se o usuário
 * está autenticado antes de permitir acesso a páginas protegidas.
 * </p>
 * 
 * <h3>Funcionamento:</h3>
 * <ol>
 * <li>Verifica se a URL é pública (não requer autenticação)</li>
 * <li>Se pública, permite o acesso</li>
 * <li>Se protegida, verifica se há usuário na sessão</li>
 * <li>Se não houver, redireciona para login</li>
 * <li>Se houver, permite o acesso</li>
 * </ol>
 * 
 * <h3>URLs Públicas:</h3>
 * <ul>
 * <li>/login.xhtml - Página de login</li>
 * <li>/oauth/callback - Callback do OAuth</li>
 * <li>/javax.faces.resource/* - Recursos JSF</li>
 * <li>/resources/* - Recursos estáticos</li>
 * </ul>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@WebFilter(filterName = "AuthenticationFilter", urlPatterns = { "/*" })
public class AuthenticationFilter implements Filter {

    private static final Logger logger = LoggerFactory.getLogger(AuthenticationFilter.class);

    /**
     * Conjunto de caminhos que não requerem autenticação.
     * Inclui a página de login, callback OAuth e recursos estáticos.
     */
    private static final Set<String> PUBLIC_PATHS = new HashSet<>(Arrays.asList(
            "/login.xhtml",
            "/login",
            "/oauth/callback",
            "/error.xhtml",
            "/index.xhtml" // Página inicial pode ser pública
    ));

    /**
     * Prefixos de caminhos que não requerem autenticação.
     * Inclui recursos do JSF e arquivos estáticos.
     */
    private static final Set<String> PUBLIC_PREFIXES = new HashSet<>(Arrays.asList(
            "/javax.faces.resource",
            "/resources",
            "/css",
            "/js",
            "/images",
            "/fonts"));

    /**
     * Extensões de arquivos que não requerem autenticação.
     */
    private static final Set<String> PUBLIC_EXTENSIONS = new HashSet<>(Arrays.asList(
            ".css",
            ".js",
            ".png",
            ".jpg",
            ".jpeg",
            ".gif",
            ".svg",
            ".ico",
            ".woff",
            ".woff2",
            ".ttf",
            ".eot"));

    // =========================================================================
    // Ciclo de Vida do Filtro
    // =========================================================================

    /**
     * Inicialização do filtro.
     * 
     * @param filterConfig Configuração do filtro
     * @throws ServletException Se houver erro na inicialização
     */
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        logger.info("AuthenticationFilter inicializado");
    }

    /**
     * Executa a filtragem da requisição.
     * 
     * @param request  Requisição
     * @param response Resposta
     * @param chain    Cadeia de filtros
     * @throws IOException      Se houver erro de I/O
     * @throws ServletException Se houver erro no servlet
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String requestURI = httpRequest.getRequestURI();
        String contextPath = httpRequest.getContextPath();

        // Remove o context path para obter o caminho relativo
        String path = requestURI.substring(contextPath.length());

        logger.trace("Filtrando requisição: {}", path);

        // Verifica se é um caminho público
        if (isPublicPath(path)) {
            logger.trace("Caminho público, permitindo acesso: {}", path);
            chain.doFilter(request, response);
            return;
        }

        // Verifica se o usuário está autenticado
        HttpSession session = httpRequest.getSession(false);
        User user = null;

        if (session != null) {
            user = (User) session.getAttribute(OAuthCallbackServlet.SESSION_USER_KEY);
        }

        if (user != null && user.isActive()) {
            // Usuário autenticado e ativo, permite acesso
            logger.trace("Usuário autenticado: {}, permitindo acesso a: {}", user.getEmail(), path);
            chain.doFilter(request, response);
        } else {
            // Usuário não autenticado, redireciona para login
            logger.debug("Usuário não autenticado, redirecionando para login. Path solicitado: {}", path);

            // Armazena a URL original para redirect após login (opcional)
            if (session != null) {
                session.setAttribute("requestedUrl", requestURI);
            }

            // Redireciona para página de login
            String loginUrl = contextPath + "/login.xhtml";
            httpResponse.sendRedirect(loginUrl);
        }
    }

    /**
     * Destruição do filtro.
     */
    @Override
    public void destroy() {
        logger.info("AuthenticationFilter destruído");
    }

    // =========================================================================
    // Métodos Auxiliares
    // =========================================================================

    /**
     * Verifica se um caminho é público (não requer autenticação).
     * 
     * @param path Caminho a verificar
     * @return true se o caminho é público
     */
    private boolean isPublicPath(String path) {
        // Verifica caminhos exatos
        if (PUBLIC_PATHS.contains(path)) {
            return true;
        }

        // Verifica prefixos
        for (String prefix : PUBLIC_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }

        // Verifica extensões de arquivo
        for (String extension : PUBLIC_EXTENSIONS) {
            if (path.endsWith(extension)) {
                return true;
            }
        }

        // Verifica se é um recurso do PrimeFaces
        if (path.contains("/primefqces_resource/") || path.contains("ln=primefaces")) {
            return true;
        }

        return false;
    }
}
