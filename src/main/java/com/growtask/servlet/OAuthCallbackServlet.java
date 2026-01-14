package com.growtask.servlet;

import java.io.IOException;

import javax.inject.Inject;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.growtask.config.OAuthConfig;
import com.growtask.model.GoogleUserInfo;
import com.growtask.model.User;
import com.growtask.service.GoogleOAuthService;
import com.growtask.service.OAuthService.OAuthException;
import com.growtask.service.UserService;

/**
 * Servlet de callback para o fluxo OAuth 2.0.
 * 
 * <p>
 * Este servlet recebe o redirecionamento do Google após o usuário
 * autorizar (ou negar) o acesso. Ele é responsável por:
 * </p>
 * 
 * <ol>
 * <li>Validar o parâmetro {@code state} (proteção CSRF)</li>
 * <li>Trocar o {@code code} por tokens de acesso</li>
 * <li>Obter informações do usuário do Google</li>
 * <li>Criar ou atualizar o usuário no sistema</li>
 * <li>Iniciar a sessão do usuário</li>
 * <li>Redirecionar para o dashboard</li>
 * </ol>
 * 
 * <h3>URL do Callback:</h3>
 * 
 * <pre>
 * GET /oauth/callback?code=XXX&state=YYY
 * </pre>
 * 
 * <h3>Parâmetros de Sucesso:</h3>
 * <ul>
 * <li>{@code code} - Código de autorização do Google</li>
 * <li>{@code state} - Token de estado para validação CSRF</li>
 * </ul>
 * 
 * <h3>Parâmetros de Erro:</h3>
 * <ul>
 * <li>{@code error} - Código do erro (ex: "access_denied")</li>
 * <li>{@code error_description} - Descrição do erro</li>
 * </ul>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@WebServlet(name = "OAuthCallbackServlet", urlPatterns = { "/oauth/callback" })
public class OAuthCallbackServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final Logger logger = LoggerFactory.getLogger(OAuthCallbackServlet.class);

    /** Chave de sessão para armazenar o usuário autenticado */
    public static final String SESSION_USER_KEY = "authenticatedUser";

    /** Chave de sessão para armazenar o access token */
    public static final String SESSION_TOKEN_KEY = "accessToken";

    /** Chave de sessão para mensagens de erro */
    public static final String SESSION_ERROR_KEY = "authError";

    @Inject
    private GoogleOAuthService oauthService;

    @Inject
    private UserService userService;

    @Inject
    private OAuthConfig oauthConfig;

    // =========================================================================
    // HTTP Methods
    // =========================================================================

    /**
     * Processa o callback do OAuth.
     * 
     * @param request  Requisição HTTP
     * @param response Resposta HTTP
     * @throws ServletException Se houver erro no servlet
     * @throws IOException      Se houver erro de I/O
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        logger.info("Recebido callback OAuth de {}", request.getRemoteAddr());

        try {
            // Verifica se houve erro no lado do Google
            String error = request.getParameter("error");
            if (error != null) {
                handleOAuthError(request, response, error);
                return;
            }

            // Obtém os parâmetros obrigatórios
            String code = request.getParameter("code");
            String state = request.getParameter("state");

            // Valida presença dos parâmetros
            if (code == null || code.isEmpty()) {
                logger.error("Código de autorização não recebido");
                redirectToLoginWithError(request, response, "Código de autorização não recebido");
                return;
            }

            if (state == null || state.isEmpty()) {
                logger.error("State token não recebido");
                redirectToLoginWithError(request, response, "Parâmetro de segurança ausente");
                return;
            }

            // Valida o state token (proteção CSRF)
            if (!oauthService.validateStateToken(state)) {
                logger.error("State token inválido ou expirado");
                redirectToLoginWithError(request, response,
                        "Token de segurança inválido ou expirado. Tente novamente.");
                return;
            }

            logger.debug("State token validado com sucesso");

            // Troca o código por tokens
            String accessToken = oauthService.exchangeCodeForTokens(code);
            logger.debug("Tokens obtidos com sucesso");

            // Obtém informações do usuário
            GoogleUserInfo googleUserInfo = oauthService.getUserInfo(accessToken);
            logger.info("Usuário autenticado: {}", googleUserInfo.getEmail());

            // Cria ou atualiza o usuário no sistema
            User user = userService.findOrCreateUser(googleUserInfo);
            logger.info("Usuário processado: id={}, email={}", user.getId(), user.getEmail());

            // Inicia a sessão do usuário
            HttpSession session = request.getSession(true);
            session.setAttribute(SESSION_USER_KEY, user);
            session.setAttribute(SESSION_TOKEN_KEY, accessToken);

            // Remove mensagens de erro anteriores
            session.removeAttribute(SESSION_ERROR_KEY);

            logger.info("Sessão iniciada para usuário: {}", user.getEmail());

            // Redireciona para o dashboard
            String successUrl = request.getContextPath() + oauthConfig.getSuccessUrl();
            logger.debug("Redirecionando para: {}", successUrl);
            response.sendRedirect(successUrl);

        } catch (OAuthException e) {
            logger.error("Erro OAuth: {} - {}", e.getErrorCode(), e.getMessage(), e);
            redirectToLoginWithError(request, response, "Erro na autenticação: " + e.getMessage());

        } catch (Exception e) {
            logger.error("Erro inesperado no callback OAuth: {}", e.getMessage(), e);
            redirectToLoginWithError(request, response, "Erro inesperado durante a autenticação");
        }
    }

    // =========================================================================
    // Métodos Auxiliares
    // =========================================================================

    /**
     * Trata erros retornados pelo Google OAuth.
     * 
     * <p>
     * Erros comuns:
     * </p>
     * <ul>
     * <li>{@code access_denied} - Usuário negou permissão</li>
     * <li>{@code invalid_request} - Requisição malformada</li>
     * <li>{@code unauthorized_client} - Cliente não autorizado</li>
     * <li>{@code unsupported_response_type} - Tipo de resposta não suportado</li>
     * <li>{@code invalid_scope} - Escopo inválido</li>
     * <li>{@code server_error} - Erro interno do Google</li>
     * </ul>
     * 
     * @param request  Requisição HTTP
     * @param response Resposta HTTP
     * @param error    Código do erro
     * @throws IOException Se houver erro de I/O
     */
    private void handleOAuthError(HttpServletRequest request, HttpServletResponse response,
            String error) throws IOException {

        String errorDescription = request.getParameter("error_description");

        logger.warn("Erro OAuth recebido: {} - {}", error, errorDescription);

        String userMessage;
        switch (error) {
            case "access_denied":
                userMessage = "Acesso negado. Você precisa autorizar o GrowTask para continuar.";
                break;
            case "invalid_request":
                userMessage = "Requisição inválida. Tente fazer login novamente.";
                break;
            case "server_error":
            case "temporarily_unavailable":
                userMessage = "O serviço de autenticação do Google está temporariamente indisponível. Tente novamente mais tarde.";
                break;
            default:
                userMessage = errorDescription != null ? errorDescription : "Erro na autenticação: " + error;
        }

        redirectToLoginWithError(request, response, userMessage);
    }

    /**
     * Redireciona para a página de login com uma mensagem de erro.
     * 
     * @param request      Requisição HTTP
     * @param response     Resposta HTTP
     * @param errorMessage Mensagem de erro para exibir
     * @throws IOException Se houver erro de I/O
     */
    private void redirectToLoginWithError(HttpServletRequest request, HttpServletResponse response,
            String errorMessage) throws IOException {

        HttpSession session = request.getSession(true);
        session.setAttribute(SESSION_ERROR_KEY, errorMessage);

        // Remove dados de autenticação parcial
        session.removeAttribute(SESSION_USER_KEY);
        session.removeAttribute(SESSION_TOKEN_KEY);

        String loginUrl = request.getContextPath() + oauthConfig.getLoginUrl();
        logger.debug("Redirecionando para login com erro: {}", loginUrl);
        response.sendRedirect(loginUrl);
    }
}
