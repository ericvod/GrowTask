# 🌱 GrowTask

<p align="center">
  <strong>Sistema de Gerenciamento de Tarefas com Autenticação Google OAuth 2.0</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-8-orange?style=for-the-badge&logo=java" alt="Java 8"/>
  <img src="https://img.shields.io/badge/JSF-2.3-blue?style=for-the-badge" alt="JSF 2.3"/>
  <img src="https://img.shields.io/badge/PrimeFaces-10.0-green?style=for-the-badge" alt="PrimeFaces 10"/>
  <img src="https://img.shields.io/badge/PostgreSQL-15-336791?style=for-the-badge&logo=postgresql" alt="PostgreSQL 15"/>
  <img src="https://img.shields.io/badge/Tomcat-9-F8DC75?style=for-the-badge&logo=apache-tomcat" alt="Tomcat 9"/>
</p>

## 📋 Índice

- [Sobre o Projeto](#-sobre-o-projeto)
- [Funcionalidades](#-funcionalidades)
- [Tecnologias](#-tecnologias)
- [Pré-requisitos](#-pré-requisitos)
- [Instalação](#-instalação)
- [Configuração do OAuth](#-configuração-do-oauth)
- [Execução](#-execução)
- [Estrutura do Projeto](#-estrutura-do-projeto)
- [API e Endpoints](#-api-e-endpoints)
- [Contribuição](#-contribuição)
- [Licença](#-licença)

## 📖 Sobre o Projeto

O **GrowTask** é uma aplicação web de gerenciamento de tarefas (To-Do List) desenvolvida com boas práticas de engenharia de software. O sistema utiliza autenticação via Google OAuth 2.0, oferecendo uma experiência segura e familiar aos usuários.

### Destaques

- ✅ **Autenticação Segura**: Login via Google OAuth 2.0
- ✅ **Interface Moderna**: UI responsiva com PrimeFaces
- ✅ **Código Limpo**: Arquitetura em camadas bem definida
- ✅ **Docker Ready**: Deploy simplificado com containers
- ✅ **Bem Documentado**: Código comentado em português

## ✨ Funcionalidades

### Autenticação

- 🔐 Login com conta Google
- 🔄 Gerenciamento automático de sessão
- 🚪 Logout seguro com revogação de token

### Gerenciamento de Tarefas

- ➕ Criar tarefas com título, descrição, prioridade e prazo
- 📝 Editar tarefas existentes
- ✅ Marcar tarefas como concluídas
- 🗑️ Excluir tarefas
- 🔍 Filtrar por status, prioridade e texto
- 📊 Dashboard com estatísticas

### Prioridades

- 🟢 **Baixa** - Tarefas sem urgência
- 🔵 **Média** - Tarefas normais
- 🟠 **Alta** - Tarefas importantes
- 🔴 **Urgente** - Tarefas críticas

### Status

- ⏳ **Pendente** - Aguardando início
- 🔄 **Em Andamento** - Sendo executada
- ✅ **Concluída** - Finalizada
- ❌ **Cancelada** - Não será realizada

## 🛠 Tecnologias

### Backend

| Tecnologia          | Versão | Descrição                |
| ------------------- | ------ | ------------------------ |
| Java                | 8      | Linguagem de programação |
| JSF (Mojarra)       | 2.3.9  | Framework web            |
| CDI (Weld)          | 3.1.9  | Injeção de dependências  |
| JPA (Hibernate)     | 5.4.33 | Persistência de dados    |
| Google OAuth Client | 1.34.1 | Autenticação OAuth 2.0   |

### Frontend

| Tecnologia | Versão | Descrição               |
| ---------- | ------ | ----------------------- |
| PrimeFaces | 10.0.0 | Componentes UI          |
| HTML5/CSS3 | -      | Estrutura e estilização |

### Infraestrutura

| Tecnologia    | Versão | Descrição              |
| ------------- | ------ | ---------------------- |
| Apache Tomcat | 9.x    | Servidor de aplicação  |
| PostgreSQL    | 15     | Banco de dados         |
| Docker        | -      | Containerização        |
| Maven         | 3.x    | Gerenciamento de build |

## 📋 Pré-requisitos

### Para Desenvolvimento

- JDK 8 (Oracle ou OpenJDK)
- Maven 3.6+
- Docker e Docker Compose (opcional)
- IDE de sua preferência (IntelliJ, Eclipse, VS Code)

### Para Produção

- Docker e Docker Compose
- Conta Google Cloud Platform (para OAuth)

## 🚀 Instalação

### 1. Clone o repositório

```bash
git clone https://github.com/ericvod/growtask.git
cd growtask
```

### 2. Configure as variáveis de ambiente

⚠️ **IMPORTANTE**: Nunca commite o arquivo `.env` com credenciais reais!

```bash
# Copie o template
cp .env.example .env

# Edite com suas credenciais REAIS
nano .env
```

O arquivo `.env` deve conter:

```env
# Banco de Dados
DB_PASSWORD=sua-senha-forte-aqui

# Google OAuth (obtenha em console.cloud.google.com)
OAUTH_CLIENT_ID=seu-client-id-aqui
OAUTH_CLIENT_SECRET=seu-client-secret-aqui
```

### 3. Build do projeto

```bash
# Com Maven
mvn clean package

# Ou com Docker
docker-compose build
```

## 🔑 Configuração do OAuth

### Passo 1: Criar Projeto no Google Cloud

1. Acesse [Google Cloud Console](https://console.cloud.google.com/)
2. Crie um novo projeto ou selecione um existente
3. Ative a **Google+ API** (ou People API)

### Passo 2: Criar Credenciais OAuth

1. Vá em **APIs & Services > Credentials**
2. Clique em **Create Credentials > OAuth Client ID**
3. Selecione **Web Application**
4. Configure:
   - **Name**: GrowTask
   - **Authorized redirect URIs**:
     - `http://localhost:8080/oauth/callback` (desenvolvimento)
     - `https://seu-dominio.com/oauth/callback` (produção)

### Passo 3: Configurar Tela de Consentimento

1. Vá em **OAuth consent screen**
2. Selecione **External**
3. Preencha as informações do app
4. Adicione os escopos:
   - `openid`
   - `email`
   - `profile`

### Passo 4: Configurar o GrowTask

Edite o arquivo `.env` ou `src/main/resources/oauth.properties`:

```properties
oauth.client.id=SEU_CLIENT_ID.apps.googleusercontent.com
oauth.client.secret=SEU_CLIENT_SECRET
```

## ▶️ Execução

### Com Docker (Recomendado)

```bash
# Iniciar todos os serviços
docker-compose up -d

# Ver logs
docker-compose logs -f app

# Acessar aplicação
open http://localhost:8080
```

### Sem Docker

1. **Inicie o PostgreSQL** na porta 5432

2. **Crie o banco de dados**:

```sql
CREATE DATABASE growtask;
CREATE USER growtask WITH PASSWORD 'sua_senha';
GRANT ALL PRIVILEGES ON DATABASE growtask TO growtask;
```

3. **Configure `persistence.xml`** com suas credenciais

4. **Execute com Maven**:

```bash
mvn tomcat7:run
# ou
mvn package && cp target/growtask.war $TOMCAT_HOME/webapps/
```

5. **Acesse** http://localhost:8080

### Comandos Úteis

```bash
# Build sem testes
mvn clean package -DskipTests

# Executar testes
mvn test

# Ver logs do Docker
docker-compose logs -f

# Parar serviços
docker-compose down

# Limpar volumes
docker-compose down -v

# Iniciar pgAdmin (interface do PostgreSQL)
docker-compose --profile tools up -d pgadmin
```

## 📁 Estrutura do Projeto

```
growtask/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/growtask/
│       │       ├── bean/           # Managed Beans (JSF)
│       │       │   ├── LoginBean.java
│       │       │   ├── TaskBean.java
│       │       │   └── UserSessionBean.java
│       │       ├── config/         # Configurações
│       │       │   └── OAuthConfig.java
│       │       ├── filter/         # Filtros Servlet
│       │       │   └── AuthenticationFilter.java
│       │       ├── model/          # Entidades JPA
│       │       │   ├── GoogleUserInfo.java
│       │       │   ├── Task.java
│       │       │   └── User.java
│       │       ├── repository/     # Repositórios JPA
│       │       │   ├── TaskRepository.java
│       │       │   └── UserRepository.java
│       │       ├── service/        # Serviços de negócio
│       │       │   ├── GoogleOAuthService.java
│       │       │   ├── OAuthService.java
│       │       │   ├── TaskService.java
│       │       │   └── UserService.java
│       │       └── servlet/        # Servlets
│       │           └── OAuthCallbackServlet.java
│       ├── resources/
│       │   ├── META-INF/
│       │   │   └── persistence.xml # Config JPA
│       │   ├── logback.xml         # Config Logging
│       │   └── oauth.properties    # Config OAuth
│       └── webapp/
│           ├── templates/          # Templates Facelets
│           │   └── main-template.xhtml
│           ├── resources/
│           │   └── css/
│           │       └── style.css
│           ├── WEB-INF/
│           │   ├── beans.xml       # Config CDI
│           │   ├── faces-config.xml
│           │   └── web.xml
│           ├── dashboard.xhtml
│           ├── error.xhtml
│           ├── index.xhtml
│           ├── login.xhtml
│           └── tasks.xhtml
├── docker/
│   └── postgres/
│       └── init/                   # Scripts de inicialização
├── .env.example                    # Exemplo de variáveis
├── .gitignore
├── docker-compose.yml
├── Dockerfile
├── pom.xml
└── README.md
```

## 🔗 API e Endpoints

### Páginas Públicas

| URL               | Descrição         |
| ----------------- | ----------------- |
| `/login.xhtml`    | Página de login   |
| `/oauth/callback` | Callback do OAuth |

### Páginas Protegidas

| URL                | Descrição                |
| ------------------ | ------------------------ |
| `/dashboard.xhtml` | Dashboard principal      |
| `/tasks.xhtml`     | Gerenciamento de tarefas |

### Fluxo de Autenticação

```
┌─────────┐      ┌──────────┐      ┌────────┐      ┌──────────┐
│ Usuário │────▶│ GrowTask │────▶│ Google │────▶│ Callback │
└─────────┘      └──────────┘      └────────┘      └──────────┘
     │                │                 │                │
     │  1. Clica      │  2. Redireciona │  3. Autoriza   │
     │  "Login"       │  para Google    │  acesso        │
     │                │                 │                │
     │                │                 │  4. Retorna    │
     │                │                 │  código        │
     │                │                 │                │
     │                │  5. Troca código por tokens      │
     │                │◀────────────────────────────────┘
     │                │
     │  6. Cria/atualiza usuário no banco
     │                │
     │  7. Redireciona para Dashboard
     │◀──────────────┘
```

## 🤝 Contribuição

1. Faça um Fork do projeto
2. Crie uma branch para sua feature (`git checkout -b feature/NovaFeature`)
3. Commit suas mudanças (`git commit -m 'Add: nova feature'`)
4. Push para a branch (`git push origin feature/NovaFeature`)
5. Abra um Pull Request

## 📄 Licença

Este projeto está sob a licença MIT. Veja o arquivo [LICENSE](LICENSE) para mais detalhes.

---

<p align="center">
  Desenvolvido com ❤️ usando Java + JSF + PrimeFaces
</p>
