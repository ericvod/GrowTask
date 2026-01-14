package com.growtask.bean;

import java.io.IOException;
import java.io.Serializable;

import javax.annotation.PostConstruct;
import javax.enterprise.context.RequestScoped;
import javax.faces.application.FacesMessage;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.inject.Inject;
import javax.inject.Named;
import javax.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.growtask.config.OAuthConfig;
import com.growtask.service.GoogleOAuthService;
import com.growtask.servlet.OAuthCallbackServlet;

/**
 * Managed Bean para controle de login.
 * 
 * <p>
 * Este bean é responsável por:
 * </p>
 * <ul>
 * <li>Iniciar o fluxo de autenticação OAuth</li>
 * <li>Exibir mensagens de erro de autenticação</li>
 * <li>Redirecionar usuários já logados</li>
 * </ul>
 * 
 * <h3>Uso em XHTML:</h3>
 * 
 * <pre>
 * &lt;p:commandButton value="Login com Google" 
 *                  action="#{loginBean.loginWithGoogle}" 
 *                  ajax="false" /&gt;
 * </pre>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Named
@RequestScoped
public class LoginBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Logger logger = LoggerFactory.getLogger(LoginBean.class);

    // =========================================================================
    // Injeções
    // =========================================================================

    @Inject
    private GoogleOAuthService oauthService;

    @Inject
    private OAuthConfig oauthConfig;

    @Inject
    private UserSessionBean userSessionBean;

    // =========================================================================
    // Campos
    // =========================================================================

    /** Mensagem de erro a exibir (se houver) */
    private String errorMessage;

    // =========================================================================
    // Inicialização
    // =========================================================================

    /**
     * Construtor padrão.
     */
    public LoginBean() {
    }

    /**
     * Inicialização pós-construção.
     * Verifica se há mensagens de erro na sessão e se o usuário já está logado.
     */
    @PostConstruct
    public void init() {
        logger.debug("Inicializando LoginBean");

        // Carrega mensagem de erro da sessão (se houver)
        loadErrorFromSession();

        // Se já está logado, redireciona para dashboard
        if (userSessionBean != null && userSessionBean.isLoggedIn()) {
            logger.debug("Usuário já logado, redirecionando para dashboard");
            redirectToDashboard();
        }
    }

    /**
     * Carrega mensagem de erro da sessão HTTP.
     */
    private void loadErrorFromSession() {
        try {
            ExternalContext externalContext = FacesContext.getCurrentInstance().getExternalContext();
            HttpSession session = (HttpSession) externalContext.getSession(false);

            if (session != null) {
                String sessionError = (String) session.getAttribute(OAuthCallbackServlet.SESSION_ERROR_KEY);
                if (sessionError != null) {
                    this.errorMessage = sessionError;
                    session.removeAttribute(OAuthCallbackServlet.SESSION_ERROR_KEY);

                    // Adiciona como mensagem do FacesContext
                    FacesContext.getCurrentInstance().addMessage(null,
                            new FacesMessage(FacesMessage.SEVERITY_ERROR, sessionError, null));

                    logger.debug("Mensagem de erro carregada: {}", sessionError);
                }
            }
        } catch (Exception e) {
            logger.warn("Erro ao carregar mensagem da sessão: {}", e.getMessage());
        }
    }

    /**
     * Redireciona para o dashboard.
     */
    private void redirectToDashboard() {
        try {
            ExternalContext externalContext = FacesContext.getCurrentInstance().getExternalContext();
            String dashboardUrl = externalContext.getRequestContextPath() + oauthConfig.getSuccessUrl();
            externalContext.redirect(dashboardUrl);
        } catch (IOException e) {
            logger.error("Erro ao redirecionar para dashboard: {}", e.getMessage());
        }
    }

    // =========================================================================
    // Ações
    // =========================================================================

    /**
     * Inicia o fluxo de login com Google OAuth.
     * 
     * <p>
     * Este método:
     * </p>
     * <ol>
     * <li>Gera um token de estado (proteção CSRF)</li>
     * <li>Constrói a URL de autorização do Google</li>
     * <li>Redireciona o usuário para o Google</li>
     * </ol>
     * 
     * <p>
     * Após o usuário autorizar, o Google redirecionará de volta
     * para o {@link OAuthCallbackServlet}.
     * </p>
     */
    public void loginWithGoogle() {
        logger.info("Iniciando fluxo de login com Google");

        try {
            // Gera state token para proteção CSRF
            String state = oauthService.generateStateToken();
            logger.debug("State token gerado");

            // Gera URL de autorização
            String authorizationUrl = oauthService.getAuthorizationUrl(state);
            logger.debug("URL de autorização gerada");

            // Redireciona para o Google
            ExternalContext externalContext = FacesContext.getCurrentInstance().getExternalContext();
            externalContext.redirect(authorizationUrl);

            logger.info("Redirecionando para Google OAuth");

        } catch (Exception e) {
            logger.error("Erro ao iniciar login com Google: {}", e.getMessage(), e);

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "Erro ao iniciar autenticação. Tente novamente.", null));
        }
    }

    /**
     * Verifica se há mensagem de erro para exibir.
     * 
     * @return true se há erro
     */
    public boolean hasError() {
        return errorMessage != null && !errorMessage.isEmpty();
    }

    // =========================================================================
    // Getters e Setters
    // =========================================================================

    /**
     * Retorna a mensagem de erro.
     * 
     * @return Mensagem de erro ou null
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Define a mensagem de erro.
     * 
     * @param errorMessage Mensagem
     */
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /**
     * Retorna o ano atual (para copyright no footer).
     * 
     * @return Ano atual
     */
    public int getCurrentYear() {
        return java.time.Year.now().getValue();
    }
}
