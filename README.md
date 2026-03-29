# access-module

Módulo de segurança **plug-and-play** em Java (Spring Boot): autenticação **OIDC/OAuth2** com **Keycloak**, **RBAC**, **ABAC** e políticas estilo **AWS IAM**. Serve para quem quer **login de usuários**, **API protegida por JWT** e **regras finas** (recurso/ação/atributos) sem reinventar segurança do zero.

---

## O que este projeto é (e para que serve)

| É | Não é |
|---|--------|
| Biblioteca/serviço que **valida tokens** e **aplica papéis e políticas** | Banco de dados de usuários |
| **Cliente OIDC** (navegador) + **Resource Server** (`/api/**` com Bearer JWT) | **API Gateway** completo (roteamento, rate limit, circuit breaker) |
| Base para **painel simples** e **exemplos de API** com IAM/ABAC | Substituto de Kong, Envoy, Spring Cloud Gateway sozinho |

**Uso típico:** você sobe o Keycloak (ou usa um já existente), configura realm/clients, coloca este módulo atrás do seu domínio (ou embute a lógica em outro Spring Boot) e passa a **confiar no Keycloak** para identidade e neste módulo para **autorização** (roles + políticas JSON).

---

## Onde ficam os usuários?

**No Keycloak** (servidor de identidade — IdP).

- Cadastro, senha, recuperação, MFA, usuários federados (LDAP, Google, etc.) ficam **no Keycloak**.
- Este projeto **não persiste** tabela de usuários; ele só **lê o JWT** emitido pelo Keycloak e extrai papéis e claims.
- Se você “tirar o Keycloak”, precisa de **outro IdP compatível com OIDC** e ajustar `issuer-uri` / clients — o conceito continua o mesmo: **usuários fora deste JAR**.

```mermaid
flowchart LR
  subgraph idp [Identidade]
    KC[Keycloak]
    U[Usuários e credenciais]
    U --> KC
  end
  subgraph app [Este módulo]
    API[API REST /api]
    WEB[Painel web]
  end
  KC -->|JWT OIDC| API
  KC -->|Login OAuth2| WEB
```

---

## Este módulo é um API Gateway?

**Não no sentido clássico.** Um API Gateway (Kong, AWS API Gateway, Spring Cloud Gateway) costuma:

- Rotear tráfego para vários microsserviços  
- TLS, rate limiting, WAF, cache na borda  

O **access-module** é um **serviço de aplicação** que:

- **Autentica** (via Keycloak) e **autoriza** (RBAC + políticas IAM no código)  
- Pode **conviver** com um gateway: o gateway termina TLS e roteia; **por trás** cada serviço valida JWT (como este módulo faz em `/api/**`)

Se no futuro você quiser “só políticas” dentro de um gateway Java, dá para extrair as classes de `security/` para um jar compartilhado — o repositório atual entrega um **app completo de referência**.

### Sem API Gateway (desenho deste repo)

O projeto foi pensado para rodar **direto**, sem gateway na frente: menos componentes, mais fácil de subir em dev e em ambientes pequenos. Em produção você pode colocar **TLS e proxy** (Nginx, load balancer, etc.) na frente sem mudar a lógica do módulo.

### Está “facilitado”? Dá para rodar em qualquer lugar?

**Facilitado** no sentido de: **Java + Maven**, configuração por **variáveis de ambiente**, padrões amplamente usados (Spring Security OAuth2). Não é “um clique sem IdP”: é preciso **um Keycloak acessível** (local com Docker ou hospedado) e **uma configuração inicial** de realm, clients e secrets — isso é o custo fixo de qualquer solução OIDC séria.

**Onde roda:** em qualquer ambiente onde você consiga **executar um JAR Spring Boot** e abrir **rede de saída até o Keycloak** (e entrada HTTP na porta do app): sua máquina, servidor Linux, VM na cloud, Kubernetes, PaaS tipo Railway/Render/Fly (com JVM), etc. Ao mudar de host ou domínio, ajuste:

- `KEYCLOAK_SERVER_URL` (e o issuer continua coerente com o realm);  
- **Redirect URIs** e **Web origins** do client no Keycloak;  
- em produção, HTTPS e cookie/sessão conforme seu domínio.

Resumo: **sim, é portátil**; **não é mágico** — o Keycloak (ou outro OIDC) precisa existir e estar alinhado à URL em que você publica o módulo.

---

## Plug-and-play: checklist rápido

1. **JDK 21+** e **Docker** (para Keycloak local) ou URL do seu Keycloak já rodando.  
2. Subir Keycloak: `docker compose up -d` neste repositório.  
3. No Admin Console do Keycloak (`http://localhost:8180`), criar realm **`access-module`** e os clients conforme a seção [Configurar o realm](#configurar-o-realm-resumo).  
4. Copiar **secrets** para variáveis de ambiente ou `application.yml`.  
5. Rodar: `mvn spring-boot:run`.  
6. **Web:** abrir `http://localhost:8080` → **Entrar com Keycloak**.  
7. **API:** obter um **access token** (fluxo do client `access-module-app`) e chamar `Authorization: Bearer <token>` em `/api/me`, `/api/orders`, etc.

Para **outro host/porta**, ajuste `KEYCLOAK_SERVER_URL` e os **Redirect URIs** no client.

---

## Como usar em outro projeto

| Cenário | O que fazer |
|---------|----------------|
| **Rodar este repo como serviço único** | Configure Keycloak, aponte seu front-end para este backend (CORS se for SPA em outro domínio) ou use só a API. |
| **Embutir no seu Spring Boot** | Copie pacotes `config`, `security`, integração Keycloak e dependências do `pom.xml`; registre `issuer-uri` e o mesmo modelo de clients; reaproveite `PolicyEvaluationService` e políticas em `resources/policies/`. |
| **Só validação JWT** | Use `spring-boot-starter-oauth2-resource-server` + um `JwtAuthenticationConverter` como o deste projeto; RBAC com `hasRole`. |
| **Políticas IAM** | Mantenha JSON em `classpath` ou carregue de banco; `PolicyEvaluationService` avalia Allow/Deny/Condition. |

**Contrato mínimo com o Keycloak:** mesmo **realm**, **issuer** alinhado ao `application.yml`, e tokens com **realm roles** (e opcionalmente claims de atributo para ABAC).

---

## Configurar o realm (resumo)

1. Crie o realm **`access-module`**.
2. **Clients**
   - **`access-module-app`**: *OpenID Connect*, *Confidential*, *Standard flow* + *Direct access grants*. *Valid redirect URI*: `http://localhost:8080/login/oauth2/code/keycloak`. Secret → `KEYCLOAK_CLIENT_SECRET`.
   - **`access-module-admin`**: *Confidential*, **Service accounts** + **Client authentication**. Em *Service account roles*, conceda o necessário em `realm-management` (ex.: `view-realm` para listar roles). Secret → `KEYCLOAK_ADMIN_CLIENT_SECRET`.
3. **Realm roles:** `USER`, `ADMIN` (o app mapeia para `ROLE_USER` / `ROLE_ADMIN`).
4. Atribua papéis aos usuários de teste.
5. **ABAC (opcional):** atributos no usuário (`department`, etc.) + *mappers* para incluir claims no token.

---

## Endpoints úteis

| Caminho | Autenticação | Descrição |
|---------|----------------|-----------|
| `GET /api/public/health` | Não | Saúde do módulo |
| `GET /api/me` | Bearer JWT | Claims e papéis no token |
| `GET /api/orders`, `GET /api/orders/{id}` | Bearer JWT | Exemplo com política IAM |
| `GET /api/reports/summary` | Bearer JWT | Exemplo relatórios |
| `GET /`, `/dashboard` | Sessão OAuth2 | Páginas web |
| `GET /admin/roles` | Sessão + `ROLE_ADMIN` | Lista roles do realm (Admin API) |

Políticas de exemplo: `src/main/resources/policies/`.

---

## Executar

```bash
docker compose up -d
export JAVA_HOME=/caminho/para/jdk-21   # se necessário
mvn spring-boot:run
```

- App: `http://localhost:8080`  
- Keycloak: `http://localhost:8180` (credenciais padrão do compose: veja `docker-compose.yml`)

---

## Variáveis de ambiente

| Variável | Descrição |
|----------|-----------|
| `KEYCLOAK_SERVER_URL` | URL base do Keycloak (default `http://localhost:8180`) |
| `KEYCLOAK_CLIENT_SECRET` | Secret do client `access-module-app` |
| `KEYCLOAK_ADMIN_CLIENT_SECRET` | Secret do client `access-module-admin` |

---

## Testes

```bash
mvn test
```

---

## Qualidade e rastreio

Bugs, gaps e **rodadas de teste** (comando, resultado, correções) ficam registados em [`docs/bugs-and-gaps.md`](docs/bugs-and-gaps.md) para o projeto ir **convergindo** ao longo das iterações.

---

## Resumo em uma frase

**Usuários no Keycloak; este módulo valida quem é e o que pode fazer (RBAC + IAM/ABAC), sem ser gateway de tráfego — é o “módulo de segurança” plug-and-play para aplicações Java que falam OIDC.**
