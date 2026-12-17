# Sistema de Chamados de Manutenção (fork do Pedro Henrique)

Fork pessoal do projeto em grupo da turma C14 (Inatel, Engenharia de Software), usado para continuar melhorando o sistema depois da entrega e da defesa da NP2. Este fork é `P-Dr0/Sistema-de-Chamado` (branch `main`); o repositório original do grupo fica na organização `C14-Inatel-2026-2`. O fork é independente: o que mudar aqui não afeta o original.

## Como trabalhar com o Pedro
- Responda em **português do Brasil**, de forma **concisa e direta**.
- Prefira entregas **completas e prontas para usar** a rascunhos parciais.
- O Pedro costuma executar os comandos Git (branch, commit, push, PR) ele mesmo. **Pergunte antes** de commitar ou dar push, a menos que ele diga o contrário.
- Seja honesto sobre limites: se não rodou algo (por exemplo `mvn test`), diga que não rodou.
- Uma branch por melhoria, commits convencionais (`feat:`, `fix:`, `refactor:`, `test:`, `ci:`, `docs:`), PR dentro do fork.
- Antes de abrir PR: `./mvnw test` precisa passar.

## Stack
Java 21, Spring Boot 4.1.1, Maven (wrapper `mvnw`), Spring Data JPA, PostgreSQL em produção (perfil `prod`, `application-prod.properties`, variável `DATABASE_URL` no formato do provedor `postgresql://usuario:senha@host/banco?...`, convertida por `config/UrlDoBancoEnvironmentPostProcessor` registrado em `META-INF/spring.factories`, ou em JDBC com `DATABASE_USERNAME`/`DATABASE_PASSWORD`) e H2 em memória em modo PostgreSQL no desenvolvimento e nos testes (`jdbc:h2:mem:chamados;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE`), esquema pelo Flyway (`db/migration`, `ddl-auto=validate`, `open-in-view=false`), Thymeleaf, JUnit 5, Mockito, JaCoCo, Jenkins, Docker (build em duas etapas), deploy no Render (`server.port=${PORT:8080}`), Spring Security 7 (`spring-boot-starter-security`) com BCrypt.

## Arquitetura
Pacote base `br.inatel.chamados`, em camadas: `controller → service → repository → banco`. O controller trata HTTP e traduz exceções; o service guarda as regras de negócio; o repository é `JpaRepository`.

| História | Responsável original | Principais arquivos |
|---|---|---|
| US01 Usuários | Eduardo | `Usuario`, `UsuarioService`, `UsuarioController`, telas de login e usuários (o `ControleAcessoInterceptor` original foi substituído pelo Spring Security) |
| US02 Abrir e consultar chamados | Pedro Henrique | `Chamado`, `ChamadoRepository`, `ChamadoConsultaService`, `ChamadoController` |
| US03 Atendimento técnico | Felipe | `ChamadoService` (regras de perfil e transição, intocadas), `Perfil`; endpoints no fork: `AtendimentoService` e `AtendimentoController` |
| US04 Locais e equipamentos | Cauã | `Local`, `Equipamento` (model, repository, service, controller) |
| US05 Histórico e filtros | Allan | `HistoricoChamado` (model, repository, service); no fork: campo `usuario`, `HistoricoController`, filtros no `GET /chamados` |
| US06 Dashboard | Pedro Cesar | `PaginaController`, `dashboard.html` (com `fetch`), Dockerfile, deploy |

No `git log`, "Pedro Maia" é o Pedro Cesar; o Pedro Henrique é "Pedro Henrique dos Santos Araujo".

### Endpoints de chamados (`ChamadoController`)
Desde o item 8b toda a API REST fica sob `/api` (as páginas ocupam `/chamados`, `/locais` etc.); abaixo, os caminhos são relativos a `/api`.
- `POST /chamados` → 201 com o chamado completo (`dto/ChamadoResponse`). Corpo `dto/AbrirChamadoRequest` (titulo, descricao, prioridade, `local: {id}`, `equipamento: {id}`); o solicitante é o usuário logado (`@AuthenticationPrincipal`; `null` com os helpers `comoX()` dos testes, por isso usar `logadoComo`).
- `GET /chamados` e `GET /chamados/{id}`. Todos os endpoints de chamados (inclusive os de atendimento) devolvem `ChamadoResponse`: solicitante e técnico como `UsuarioResumo` (id, nome), `LocalResumo`, `EquipamentoResumo` (id, nome, marca, numeroSerie). `/api/tecnicos` também usa `UsuarioResumo`.
- Tratamento de erros: `ApiExceptionHandler` (`@RestControllerAdvice` só para `@RestController`) faz `IllegalArgumentException` → 400, `NoSuchElementException` → 404 e `AcessoNegadoException` → 403, com a mensagem como texto. `DataIntegrityViolationException` continua tratada no `LocalController` (nome duplicado); no `ChamadoController` o handler saiu, porque os vínculos são validados antes de salvar.
- `service/AberturaChamadoService` (`@Transactional`) monta o chamado: valida prioridade, carrega solicitante, local e equipamento (400 "Local não encontrado: N" / "Equipamento não encontrado: N"), equipamento sem local leva o chamado ao local do equipamento, equipamento de outro local → 400; depois delega a `ChamadoService.abrirChamado` (título e descrição em `validarTextoObrigatorio`).

## Testes
- Unitários com `@ExtendWith(MockitoExtension.class)`, `@Mock` e stubs com `when(...)`.
- Os testes unitários do controller chamam os métodos diretamente, sem HTTP.
- Testes de integração em `src/test/java/br/inatel/chamados/integracao/`: herdam de `IntegracaoTest` (`@SpringBootTest`, `@AutoConfigureMockMvc` de `org.springframework.boot.webmvc.test.autoconfigure`, dependência `spring-boot-starter-webmvc-test`, `@Transactional` com rollback, admin `admin@teste.com` / `SenhaAdmin#2026` via propriedades). Manter as mesmas propriedades em todas as classes para reaproveitar o contexto. Para simular requisições separadas no mesmo teste, usar `entityManager.flush()` e `clear()` (senão o GET devolve a instância em cache do POST). Extrair valores do JSON com `com.jayway.jsonpath.JsonPath`.
- Estilos de injeção: `@InjectMocks` (`ChamadoControllerTest`, `ChamadoVinculosTest`) e construtor manual no `@BeforeEach` (`ChamadoConsultaServiceTest`).
- Estado na entrega: 102 testes. Após o PR #1: 108. Após os testes de integração (PR #5): 135. Após as regras da US04 (PR #6): 155. Após o Spring Security (PR #7): 167. Após o atendimento técnico (PR #8): 200. Após histórico e filtros (PR #9): 221. Após as páginas separadas (PR #11): 238. Após os DTOs (PR #12): 250. Após o PostgreSQL (item 9): 257; com a URL do provedor: 264, cobertura de cerca de 96% das linhas e 84% dos branches.
- `./mvnw test` local roda com JDK mais novo que o 21 (25 e 27 já usados) e mostra avisos do JaCoCo ("Unsupported class file major version") em classes geradas pelo Mockito; não falha o build.

## Pipeline da NP2 (Jenkinsfile, agente Windows, `bat`; mantido só como registro, a CI do fork é o GitHub Actions)
Validate → Build (`mvn -B clean -DskipTests package` + checagem do JAR `target\sistema-chamados-manutencao-0.0.1-SNAPSHOT.jar`) → Tests and Coverage (`mvn -B test`, `mvn -B jacoco:report`) → Package (parcialmente redundante com o Build) → Deploy Externo (deploy hook do Render na credencial `render-deploy-hook`).
`post always`: `junit` e `recordCoverage` (JaCoCo). Não há `archiveArtifacts` nem bloco `triggers`. O deploy do Render constrói pelo próprio Dockerfile; o JAR do pipeline não vai para produção.

## Atendimento técnico (US03)
- `AtendimentoController` em `/api/chamados`: `GET /atribuidos` (TECNICO), `PATCH /{id}/tecnico` `{"tecnicoId"}` (ADMIN), `PATCH /{id}/status` `{"status"}` (TECNICO e ADMIN). Corpos são records em `dto/` (`AtribuirTecnicoRequest`, `AtualizarStatusRequest`).
- `AtendimentoService` (`@Transactional`) decide quem age e delega ao `ChamadoService` do Felipe: busca o chamado pelo `ChamadoConsultaService` (404); técnico só altera chamados dele (senão `AcessoNegadoException` → 403); técnico que inicia chamado sem técnico assume; admin só inicia com técnico atribuído; não atribui técnico a chamado RESOLVIDO ou FECHADO.
- Regras do `SecurityConfig` para esses endpoints ficam **antes** do `GET /api/chamados/*` público.
- Testes de integração que usam `@AuthenticationPrincipal` precisam de usuário real: `logadoComo(usuario)` na base `IntegracaoTest` (os helpers `comoTecnico()` etc. usam `User` do Spring e o principal chega `null`).
- Toda mudança de status bem-sucedida chama `HistoricoChamadoService.registrarHistorico(chamado, anterior, novo, responsavel)`; o status anterior é lido antes de delegar (o `ChamadoService` altera a mesma instância). Não há tela no dashboard.

## Histórico e filtros (US05)
- `HistoricoChamado.usuario` (`usuario_id`, anulável): quem mudou o status. Construtor antigo do Allan mantido; há sobrecarga com `Usuario`.
- `GET /api/chamados/{id}/historico` (`HistoricoController`, público, 404 se o chamado não existe) devolve `dto/HistoricoResponse` (id, statusAnterior, statusNovo, data, responsavel = nome, perfilResponsavel). Sem e-mail e sem o chamado aninhado. Primeiro DTO de resposta do projeto.
- Só mudanças de status entram no histórico (o modelo exige status anterior e novo); atribuição de técnico e abertura não são registradas.
- Filtros em `GET /api/chamados`: `status`, `prioridade`, `tecnicoId` (opcionais, combináveis). `ChamadoConsultaService.filtrar` usa `listarTodos()` sem filtros (resposta igual à de antes) e `ChamadoRepository.filtrar` (JPQL com `left join c.tecnico`, parâmetro nulo não filtra, `order by c.id`) com filtros.
- `ApiExceptionHandler` trata `MethodArgumentTypeMismatchException` → 400 "Valor inválido para o parâmetro X: Y".

## Segurança (Spring Security)
- `config/SecurityConfig`: matriz de acesso. Público: páginas `/`, `/dashboard`, `/chamados`, `/chamados/*`, `/locais`, `/equipamentos`, login, estáticos e `GET` da API (`/api/chamados`, `/api/chamados/*`, `/api/chamados/*/historico`, `/api/locais`, `/api/equipamentos`). Logado: `/chamados/novo` e `POST /api/chamados`. `TECNICO`: `/atendimentos`. `ADMIN`: `POST /api/locais`, `POST /api/equipamentos`, `GET /api/tecnicos`, `/usuarios/**`. Rotas da API sem login → 401 (`HttpStatusEntryPoint`); páginas → redirect para `/usuarios/login` (`LoginUrlAuthenticationEntryPoint`), os dois registrados explicitamente para não depender do cabeçalho `Accept`.
- `formLogin` em `/usuarios/login` com campos `email` e `senha`; falha → `/usuarios/login?erro`; logout em `POST /usuarios/logout` → `?saiu`. O `UsuarioController` só tem o GET da tela de login.
- `UsuarioDetailsService` carrega por e-mail (normalizado) e devolve `UsuarioAutenticado` (id, nome, email, perfil; papel `ROLE_<perfil>`; apaga o hash após o login). Usar `@AuthenticationPrincipal UsuarioAutenticado` no item 7.
- `ContaDemonstracao`: conta visitante (`visitante@chamados.com` / `visitante`, `SOLICITANTE`), `app.demo.*` / `DEMO_*`; a senha é pública e aparece em campos ocultos do formulário "Entrar como visitante".
- `UsuarioLogadoAdvice` coloca `usuarioLogado` (nome, perfil, `admin`) no model de `PaginaController` e `UsuarioController`; o cabeçalho do dashboard mostra nome, perfil, link "Usuários" (admin) e "Sair", ou "Entrar".
- CSRF: formulários Thymeleaf com `th:action` recebem o token sozinhos; o dashboard tem `<meta name="_csrf">` e `_csrf_header`, e `cabecalhosJson()` envia no `fetch`. `enviarJson` mostra mensagens para 401 e 403.
- Testes: `spring-boot-starter-security-test`; base `IntegracaoTest` tem `comoSolicitante()`, `comoTecnico()`, `comoAdmin()`; POSTs precisam de `.with(csrf())`. Login real com `formLogin("/usuarios/login").userParameter("email").passwordParam("senha")`. O builder `logout()` não aceita sessão: usar `post("/usuarios/logout").session(s).with(csrf())`. Redirects do Spring Security 7 são relativos (`redirectedUrl("/usuarios/login")`).
- `UsuarioService.autenticar` ficou sem uso (o login é do Spring Security); mantido com seus testes, candidato a remoção.

## Pontos fracos conhecidos
- O plano gratuito do Render dorme (cold start). A conta de visitante é pública e, com banco persistente, os chamados criados por ela ficam guardados.
- O JavaScript das páginas não tem testes automatizados.
- Bean Validation (`@Valid`) só é usado no `Usuario`; o tratamento de exceções está dentro de cada controller.

## Roadmap de melhorias (começa nas férias)
1. ✅ **Segurança rápida (PR #1, mergeado):** `@JsonIgnore` na senha do `Usuario` (com teste garantindo que o JSON não contém `senha`), desligar o console H2 fora do dev, remover a senha padrão do admin em produção (definir `ADMIN_PASSWORD` no Render).
2. ✅ **README honesto (PR #2, mergeado):** Gestão Ágil sem Scrum fictício, crédito ao grupo, como rodar, corrigir contagem de testes, tecnologias e estrutura de pastas, links do fork. Mover o material da NP2 (refactorings, uso de IA) para `docs/NP2.md`.
3. ✅ **Maven wrapper (`mvnw`, PR #3, mergeado)**: wrapper 3.3.4, tipo `only-script` (sem JAR no repositório), Maven 3.9.16; `.gitattributes` fixa LF no `mvnw` e CRLF no `.cmd`. Dockerfile e Jenkinsfile continuam usando `mvn` (Docker não está instalado na máquina do Pedro para testar).
4. ✅ **GitHub Actions (PR #4, mergeado; primeiro build e deploy verdes em 15/12/2026):** `.github/workflows/ci.yml` com job `build` (checkout@v7, setup-java@v6 Temurin 21 com cache Maven, `./mvnw validate`, `./mvnw verify` — o `jacoco:report` está ligado à fase `test` no `pom.xml` —, `test -f` no JAR, resumo da cobertura no job summary, `upload-artifact@v7` de relatórios e JAR) e job `deploy` (`needs: build`, só na `main` em push ou execução manual, environment `producao`, `curl` no secret `RENDER_DEPLOY_HOOK`; falha se o secret não existir). O Auto-Deploy do Render deve ficar **Off** para não haver deploy duplo. Jenkinsfile mantido como registro da NP2, sem uso no fork.
5. ✅ **Testes de integração (PR #5, mergeado):** 25 testes com `MockMvc` (chamados, locais e equipamentos, login e acesso de `/usuarios`, dashboard, console do H2) e 2 testes unitários de `listarTodos`. Revelaram que o `ControleAcessoInterceptor` dependia de `getServletPath()` (vazio no MockMvc e frágil se o mapeamento do servlet mudar); corrigido para usar `getRequestURI()` menos o context path.
5b. ✅ **Regras da US04 (PR #6, mergeado).**
6. ✅ **Controle de acesso com Spring Security (PR #7, mergeado):** decidido em 15/12/2026 trocar o interceptor pelo Spring Security (CSRF, troca de sessão, `@AuthenticationPrincipal` para o item 7). Decisão de produto: projeto de portfólio, então ver é público e alterar exige login, com botão "Entrar como visitante" (conta `SOLICITANTE`). Detalhes na seção Segurança.
7. ✅ **Atendimento técnico (US03, PR #8, mergeado):** endpoints, `AtendimentoService` e `ApiExceptionHandler`; detalhes na seção Atendimento técnico.
7b. ✅ **Histórico e filtros (US05, PR #9, mergeado):** detalhes na seção Histórico e filtros.
7c. ✅ **DTOs nas respostas** (PR #12, mergeado): `ChamadoResponse` sem e-mail, `POST` com vínculos completos, solicitante pelo login e vínculos validados no `AberturaChamadoService`. Locais e equipamentos seguem como entidades.
8. ✅ **Frontend com boas práticas de UI/UX**, em dois PRs. 8a ✅ (PR #10): CSS e JS extraídos para `static/css/dashboard.css` e `static/js/dashboard.js` sem mudança (HTML renderizado comparado antes e depois: idêntico). 8b ✅ (PR #11, mergeado; refeito a pedido do Pedro: "separar em páginas", sem se apegar à versão anterior). Decisões dele: API movida para `/api/...` (`/api/chamados`, `/api/locais`, `/api/equipamentos`, `/api/tecnicos`), páginas com endereços limpos; páginas com JavaScript (`fetch`); menu lateral. Ele não gostou do excesso de informação, dos botões de "acesso rápido" com dados crus e da janela de detalhe. Estrutura: `templates/fragments/layout.html` (fragmentos `head(titulo)` com metas `_csrf`, `usuario-perfil`, `usuario-id`, e `menu(ativo)` com `th:aria-current`); páginas `dashboard` (início, servida pelo `PaginaController`), `chamados`, `chamado-novo`, `chamado-detalhe`, `atendimentos`, `locais`, `equipamentos` (`TelasController`), `usuarios`, `usuario-form`, `login`, `error`. CSS único `static/css/app.css`; JS `static/js/app.js` (`window.App`: `api`, `criar`, `etiqueta`, `avisar`, `usuario`) carregado no head sem defer e um script por página no fim do body; DOM sempre por `textContent`. `SecurityConfig` separa API (401) de páginas (redirect) pelo prefixo `/api/`; login redireciona para `/`. `UsuarioLogado` ganhou `isTecnico()`, `getPerfilRotulo()` e `getInicial()`. Não há navegador automatizável na máquina do Pedro (sem Chrome/Chromium/Node); o JS foi verificado por sintaxe (`jsc`) e pelos endpoints com `curl`. Pendências: menu fixo, feedback de sucesso e erro, validação de formulários, estados vazios e de carregamento, etiquetas de status e prioridade com cor mais texto, filtros, responsividade, acessibilidade (contraste, foco, `label`), CSS único com variáveis. Medir com Lighthouse.
9. ✅ **Banco persistente (PostgreSQL)** (PR #13, mergeado; produção conectada ao Neon em 17/12/2026, conferido no banco: migração V1 aplicada e contas iniciais criadas pelo deploy): Flyway (`spring-boot-starter-flyway` + `flyway-database-postgresql`) com `V1__esquema_inicial.sql` portável (H2 em modo PostgreSQL e Postgres): `GENERATED BY DEFAULT AS IDENTITY`, `descricao VARCHAR(1000)`, enums em `VARCHAR(20)` com `CHECK`, chaves estrangeiras e índices nomeados. Entidades ajustadas para bater no `validate` (`length = 1000` na descrição, `length = 20` nos enums); `AberturaChamadoService` recusa título acima de 255 e descrição acima de 1000 caracteres (400). Perfil `prod` sem `DATABASE_URL` não sobe, de propósito. Teste `PostgresIntegracaoTest` com Postgres 18 embutido (`io.zonky.test:embedded-postgres` 2.2.3 + BOM de binários 18.7.0 + `embedded-postgres-binaries-darwin-arm64v8` para o Mac do Pedro), contexto próprio com `@DirtiesContext`. Banco de produção: **Neon**, projeto `sistema-chamados` (`noisy-butterfly-91392467`, org `org-calm-waterfall-52801049`, branch `main`, região `aws-us-east-1`, Virgínia, a mesma região do serviço no Render; Postgres 18). Criado em 17/12/2026 para substituir o primeiro projeto, `orange-river-00803538` (`aws-sa-east-1`, São Paulo), que deixava cada consulta atravessando o continente; o projeto antigo foi apagado no mesmo dia, depois de confirmar a produção no novo. O app foi ligado com `neon init` em 17/12/2026 com `neon init` (CLI do Neon via npm; Node instalado pelo Homebrew; arquivos `neon.ts`, `package.json`, `.neon` e `.env.local`, os dois últimos ignorados pelo Git). A senha do primeiro projeto vazou numa saída de comando e foi trocada no mesmo dia; nunca imprimir o `.env.local`. Conexão real testada num branch temporário (apagado depois). Motivo da escolha: **Neon** (gratuito, sem expiração; o Postgres gratuito do Render expira em cerca de 30 dias); usar o host direto (sem `-pooler`), porque o Hikari já faz o pool. Em produção as contas iniciais são criadas só uma vez (mudar `ADMIN_PASSWORD` depois não altera a senha). Testado de ponta a ponta com o JAR no perfil `prod` contra um Postgres embutido local: migração aplicada, dados mantidos após reinício.

Extras menores, sem ordem:
- 🚧 **Dependabot** (em andamento): `.github/dependabot.yml` com Maven, GitHub Actions e Docker semanais (segunda, 8h, horário de Brasília) e npm (pacotes do Neon) mensal; grupos `spring-boot`, `testes` (zonky, JaCoCo), `demais` (minor e patch), `actions` e `neon`; *major* ignorado no Maven e no Docker (Spring Boot 5 e Java acima do 21 são migrações à mão); commits `build(deps)` e `ci(deps)`. Alertas e atualizações de segurança são ligados nas configurações do repositório no GitHub (Settings → Code security), não no arquivo. Merge sempre manual, depois da CI.
- OpenAPI/Swagger.
- `@Valid` nos chamados.

## Deploy
Serviço próprio no Render (criado em dezembro de 2026, região Virgínia, EUA): https://sistema-de-chamado-pedro.onrender.com — Docker, plano Free, variáveis `ADMIN_PASSWORD` e `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=75` (com o item 9: `SPRING_PROFILES_ACTIVE=prod` e `DATABASE_URL` com a URL direta do Neon, sem `-pooler`). Os links do grupo (`sistema-chamados-manutencao.onrender.com`) só aparecem em `docs/NP2.md`.

Decisões já tomadas: o deploy fica no **Render** (alternativas avaliadas: Cloud Run, Koyeb, GitHub Student Pack; Render mantido por ser grátis, sem cartão e já integrado ao Dockerfile); o GitHub Pages foi descartado para a aplicação.
