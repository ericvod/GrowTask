# ============================================================
# Dockerfile para GrowTask
#
# Imagem: Tomcat 9 com Java 8
# 
# Build:
#   docker build -t growtask:latest .
#
# Run:
#   docker run -p 8080:8080 \
#     -e OAUTH_CLIENT_ID=your_client_id \
#     -e OAUTH_CLIENT_SECRET=your_client_secret \
#     growtask:latest
#
# Autor: ericvod
# Versão: 1.0
# Data: 2026-01-13
# ============================================================

# -------------------------------------------------------------
# Stage 1: Build
# Usa Maven para compilar e empacotar a aplicação
# -------------------------------------------------------------
FROM maven:3.8-openjdk-8 AS builder

LABEL maintainer="ericvod"
LABEL description="GrowTask Build Stage"

WORKDIR /build

# Copia apenas os arquivos de dependência primeiro (cache de layers)
COPY pom.xml .

# Download das dependências (cached se pom.xml não mudar)
RUN mvn dependency:go-offline -B

# Copia o código fonte
COPY src ./src

# Compila e empacota
RUN mvn clean package -DskipTests -B

# Verifica se o WAR foi gerado
RUN ls -la target/*.war

# -------------------------------------------------------------
# Stage 2: Runtime
# Imagem final otimizada com apenas o necessário
# -------------------------------------------------------------
FROM tomcat:9.0-jdk8-openjdk-slim

LABEL maintainer="ericvod"
LABEL description="GrowTask Application Server"
LABEL version="1.0"

# Variáveis de ambiente para configuração
ENV CATALINA_HOME=/usr/local/tomcat \
    APP_NAME=growtask \
    TZ=America/Sao_Paulo \
    JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC -Djava.security.egd=file:/dev/./urandom"

# Configuração de timezone
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# Remove aplicações padrão do Tomcat
RUN rm -rf ${CATALINA_HOME}/webapps/*

# Cria diretório para logs
RUN mkdir -p ${CATALINA_HOME}/logs/growtask

# Copia o WAR da aplicação
COPY --from=builder /build/target/growtask.war ${CATALINA_HOME}/webapps/ROOT.war

# Cria script de inicialização para passar ENV vars como system properties
RUN echo '#!/bin/bash\n\
    export JAVA_OPTS="$JAVA_OPTS \
    -Ddb.host=${DB_HOST:-postgres} \
    -Ddb.port=${DB_PORT:-5432} \
    -Ddb.name=${DB_NAME:-growtask} \
    -Ddb.user=${DB_USER:-growtask} \
    -Ddb.password=${DB_PASSWORD:-CHANGE_ME}"\n\
    exec catalina.sh run' > ${CATALINA_HOME}/bin/start-app.sh \
    && chmod +x ${CATALINA_HOME}/bin/start-app.sh

# Cria usuário não-root para segurança
RUN groupadd -r tomcat && useradd -r -g tomcat tomcat \
    && chown -R tomcat:tomcat ${CATALINA_HOME}

# Muda para usuário não-root
USER tomcat

# Expõe porta do Tomcat
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8080/health || exit 1

# Comando de inicialização
CMD ["/usr/local/tomcat/bin/start-app.sh"]
