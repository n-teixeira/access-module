# Registro de bugs, gaps e rodadas de teste

Documento vivo para **convergir** qualidade: a cada rodada registamos o que correu, falhas encontradas, correção aplicada e o que ficou em aberto. As rodadas seguintes baseiam-se neste histórico para não repetir regressões e para fechar gaps por prioridade.

---

## Como usar

1. **Antes de uma rodada:** definir objetivo (ex.: só unitários, smoke manual, varredura de segurança).
2. **Durante:** comandos exatos, ambiente (`JAVA_HOME`, branch, commit se aplicável).
3. **Depois:** preencher a secção da rodada com **pass/fail**, bugs com **ID**, gaps com **G-ID**, e estado **aberto / corrigido / aceite**.
4. **Convergência:** na tabela final do documento, atualizar contadores e “próximo foco”.

Convenções de ID:

| Prefixo | Significado |
|---------|-------------|
| `BUG-xxx` | Comportamento incorreto ou falha reproduzível |
| `GAP-xxx` | Limitação, dívida técnica ou risco aceite (não necessariamente bug) |
| `RND-n` | Rodada de teste número `n` |

---

## Linha do tempo de correções (baseline — antes de RND-1 formal)

Registo retroactivo das alterações já feitas no repositório (auditorias anteriores), para rastreabilidade.

| ID | Problema | Correção / decisão |
|----|----------|-------------------|
| BUG-001 | `PolicyEvaluationService.matchWildcard` tratava `*` com regex frágil; caracteres especiais em padrões IAM podiam alterar semântica ou permitir ReDoS | Glob seguro: segmentos literais com `Pattern.quote`, `*` → `.*` |
| GAP-001 | Operadores IAM além de `StringEquals` eram ignorados (política mais permissiva que o JSON) | Fail-closed: `Condition` só com chave única `StringEquals`; outros operadores → nega |
| BUG-002 | `Map.of` em `/api/me` com claims `null` (ex.: sem `realm_access`) → NPE | `LinkedHashMap` + `jwt.hasClaim(...)` antes de incluir |
| BUG-003 | `KeycloakJwtAuthenticationConverter`: `Map<?, ?>` do `resource_access` não aplicável a `addRoles(..., Map<String,?>)` | Assinatura `Map<?, ?>` + import `List` |
| BUG-004 | Thymeleaf `th:classappend` na sidebar com expressão incorrecta (`${activePage} == …`) | SpEL correcto: `${activePage == 'dashboard'} ? ' active' : ''` |
| GAP-002 | Sem testes de integração (MockMvc + JWT); CORS não configurado; startup depende do issuer Keycloak | Aceite até haver perfil `test` / pipeline; documentado no README |

---

## RND-1 — `mvn clean test` (unitários)

| Campo | Valor |
|--------|--------|
| Data | 2026-03-28 |
| Ambiente | JDK 21 (`JAVA_HOME=/usr/lib/jvm/java-21`), Linux |
| Comando | `mvn -q clean test` |
| Resultado | **PASS** (exit 0) |
| Testes executados | `PolicyEvaluationServiceTest` (incl. glob literal, deny vs allow, StringEquals, operador desconhecido) |

### Achados nesta rodada

| ID | Tipo | Descrição | Estado |
|----|------|-----------|--------|
| — | — | Nenhuma falha de teste ou compilação | — |

### Gaps observados (sem falha de teste)

| ID | Descrição | Prioridade | Próximo passo sugerido |
|----|-----------|------------|-------------------------|
| GAP-003 | Cobertura limitada a `PolicyEvaluationService`; REST e Security não têm testes automatizados | Média | Adicionar `@WebMvcTest` ou `@SpringBootTest` + JWT mock |
| GAP-004 | `KeycloakAdminService` não distingue “lista vazia” de “erro de rede” | Baixa | Retorno tipado (`Result`) ou métrica de falha |

---

## RND-2 — unitários + smoke WebMvc (`/api/public`)

| Campo | Valor |
|--------|--------|
| Data | 2026-03-28 |
| Objetivo | Repetir `mvn clean test`; acrescentar teste de smoke ao endpoint público; documentar falha de contexto e correção |
| Ambiente | JDK 21 (`JAVA_HOME=/usr/lib/jvm/java-21`), Linux |
| Comando | `mvn -q clean test` |
| Resultado | **PASS** (exit 0) |
| Testes | `PolicyEvaluationServiceTest` + `ApiPublicControllerTest` |

### Achados nesta rodada

| ID | Tipo | Descrição | Correção | Estado |
|----|------|-----------|----------|--------|
| BUG-005 | Teste / contexto | `@WebMvcTest` no projeto com OAuth2 client + resource server: contexto falha (`OAuth2ClientWebMvcSecurityConfiguration` / dependências de issuer) | `excludeAutoConfiguration`: `SecurityAutoConfiguration`, `OAuth2ClientAutoConfiguration`, `OAuth2ResourceServerAutoConfiguration` + `addFilters = false` para isolar `ApiPublicController` | Corrigido |

### GAP-003 (progresso)

- **Parcial:** existe smoke automatizado para `GET /api/public/health` (`ApiPublicControllerTest`), sem Keycloak.
- **Em aberto:** testes com `SecurityFilterChain` real e JWT mockado (ou Testcontainers Keycloak) para `/api/me`, `/api/orders`, etc.

---

## RND-3 — _(template para a próxima rodada)_

| Campo | Valor |
|--------|--------|
| Data | _YYYY-MM-DD_ |
| Objetivo | _ex.: smoke manual Docker Compose + login + /admin; ou testes JWT_ |
| Comando / passos | _…_ |
| Resultado | _PASS / FAIL_ |

### Bugs / gaps

| ID | Tipo | Descrição | Correção | Estado |
|----|------|-----------|----------|--------|
| | | | | |

---

## Convergência (resumo)

| Métrica | Valor |
|---------|--------|
| Rodadas documentadas | 2 (RND-1, RND-2) + baseline |
| Bugs corrigidos (baseline + RND-2) | 5 (incl. BUG-005 teste) |
| Gaps abertos rastreados | 4 (GAP-001 a GAP-004); **GAP-003** parcialmente mitigado |
| **Próximo foco sugerido** | RND-3: JWT + Security (`@SpringBootTest` + `@MockBean JwtDecoder` ou `SecurityMockMvcRequestPostProcessors.jwt()`), ou checklist manual com Keycloak no Docker |

---

## Notas

- Quando corrigir um bug, referenciar o **ID** no commit ou na descrição do PR.
- Gaps podem ser **aceites** explicitamente (produto não precisa da funcionalidade neste release).
- Renumerar IDs apenas se reorganizar o documento; preferir IDs estáveis no tempo.
