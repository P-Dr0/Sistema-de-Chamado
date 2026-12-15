# Sistema de Chamados de Manutenção (fork do Pedro Henrique)

Fork pessoal do projeto em grupo da turma C14 (Inatel, Engenharia de Software), usado para continuar melhorando o sistema depois da entrega e da defesa da NP2. Este fork é `P-Dr0/Sistema-de-Chamado` (branch `main`); o repositório original do grupo fica na organização `C14-Inatel-2026-2`. O fork é independente: o que mudar aqui não afeta o original.

## Como trabalhar com o Pedro
- Responda em **português do Brasil**, de forma **concisa e direta**.
- Prefira entregas **completas e prontas para usar** a rascunhos parciais.
- O Pedro costuma executar os comandos Git (branch, commit, push, PR) ele mesmo. **Pergunte antes** de commitar ou dar push, a menos que ele diga o contrário.
- Seja honesto sobre limites: se não rodou algo (por exemplo `mvn test`), diga que não rodou.
- Uma branch por melhoria, commits convencionais (`feat:`, `fix:`, `refactor:`, `test:`, `ci:`, `docs:`), PR dentro do fork.
- Antes de abrir PR: `mvn test` precisa passar.

## Stack
Java 21, Spring Boot 4.1.1, Maven, Spring Data JPA, H2 em memória (`jdbc:h2:mem:chamados`, perde os dados ao reiniciar), Thymeleaf, JUnit 5, Mockito, JaCoCo, Jenkins, Docker (build em duas etapas), deploy no Render (`server.port=${PORT:8080}`), BCrypt (`spring-security-crypto`).

## Arquitetura
Pacote base `br.inatel.chamados`, em camadas: `controller → service → repository → banco`. O controller trata HTTP e traduz exceções; o service guarda as regras de negócio; o repository é `JpaRepository`.

| História | Responsável original | Principais arquivos |
|---|---|---|
| US01 Usuários | Eduardo | `Usuario`, `UsuarioService`, `UsuarioController`, `ControleAcessoInterceptor` (protege só `/usuarios`), telas de login e usuários |
| US02 Abrir e consultar chamados | Pedro Henrique | `Chamado`, `ChamadoRepository`, `ChamadoConsultaService`, `ChamadoController` |
| US03 Atendimento técnico | Felipe | `ChamadoService`, `Perfil` |
| US04 Locais e equipamentos | Cauã | `Local`, `Equipamento` (model, repository, service, controller) |
| US05 Histórico e filtros | Allan | `HistoricoChamado` (model, repository, service) |
| US06 Dashboard | Pedro Cesar | `PaginaController`, `dashboard.html` (com `fetch`), Dockerfile, deploy |

No `git log`, "Pedro Maia" é o Pedro Cesar; o Pedro Henrique é "Pedro Henrique dos Santos Araujo".

### Endpoints de chamados (`ChamadoController`)
- `POST /chamados` → 201 com o chamado salvo.
- `GET /chamados` e `GET /chamados/{id}`.
- Tratamento de erros no próprio controller: `IllegalArgumentException` → 400, `NoSuchElementException` → 404, `DataIntegrityViolationException` → 400 ("Dados inválidos: verifique se o solicitante, o local e o equipamento informados existem").
- A prioridade é validada no controller; título e descrição, no `ChamadoService` (`validarTextoObrigatorio`).
- Vínculos opcionais do chamado com solicitante, local e equipamento: o `POST` envia só `{"id": N}`; o service não confere a existência, quem barra é a chave estrangeira do banco.

## Testes
- Unitários com `@ExtendWith(MockitoExtension.class)`, `@Mock` e stubs com `when(...)`.
- Os testes do controller chamam os métodos diretamente, sem HTTP. O HTTP real foi verificado à mão com `curl`.
- Estilos de injeção: `@InjectMocks` (`ChamadoControllerTest`, `ChamadoVinculosTest`) e construtor manual no `@BeforeEach` (`ChamadoConsultaServiceTest`).
- Estado na entrega: 102 testes passando, `BUILD SUCCESS` validado localmente.

## Pipeline atual (Jenkinsfile, agente Windows, `bat`)
Validate → Build (`mvn -B clean -DskipTests package` + checagem do JAR `target\sistema-chamados-manutencao-0.0.1-SNAPSHOT.jar`) → Tests and Coverage (`mvn -B test`, `mvn -B jacoco:report`) → Package (parcialmente redundante com o Build) → Deploy Externo (deploy hook do Render na credencial `render-deploy-hook`).
`post always`: `junit` e `recordCoverage` (JaCoCo). Não há `archiveArtifacts` nem bloco `triggers`. O deploy do Render constrói pelo próprio Dockerfile; o JAR do pipeline não vai para produção.

## Pontos fracos conhecidos
- README "Gestão Ágil" afirma Scrum, mas não houve sprints nem reuniões; precisa de texto honesto.
- Sem `mvnw`.
- JSON do chamado pode expor o hash da senha do `Usuario` dentro de `solicitante`.
- US03 e US05 só têm service e testes, sem endpoints.
- Controle de acesso só em `/usuarios`.
- Não há testes de integração com HTTP real.
- Não há teste unitário de `ChamadoConsultaService.listarTodos`.
- H2 em memória; o plano gratuito do Render também dorme (cold start).
- Dashboard sem links para login e usuários.
- `spring.h2.console.enabled=true` também em produção (usuário `sa` sem senha); não verificado se `/h2-console` responde no Render com Spring Boot 4.
- Senha padrão do admin (`Admin@123`) publicada no README e usada como fallback no `application.properties`.
- README desatualizado: diz 102 e 101 testes, lista PostgreSQL sem usar, "Organização do Projeto" só mostra `dashboard.html`, links apontam para o repositório, Jira e Render do grupo.
- `dashboard.html` tem cerca de 2600 linhas com CSS e JS embutidos.
- Bean Validation (`@Valid`) só é usado no `Usuario`; o tratamento de exceções está dentro de cada controller.

## Roadmap de melhorias (começa nas férias)
1. **Segurança rápida (1 PR pequeno):** `@JsonIgnore` na senha do `Usuario` (com teste garantindo que o JSON não contém `senha`), desligar o console H2 fora do dev, remover a senha padrão do admin em produção (definir `ADMIN_PASSWORD` no Render).
2. **README honesto:** Gestão Ágil sem Scrum fictício, crédito ao grupo, como rodar, corrigir contagem de testes, tecnologias e estrutura de pastas, links do fork. Mover o material da NP2 (refactorings, uso de IA) para `docs/NP2.md`.
3. **Maven wrapper (`mvnw`)**, antes da CI, para a pipeline usar `./mvnw`.
4. **Migrar o pipeline para GitHub Actions**, mantendo o deploy no Render (hook como secret `RENDER_DEPLOY_HOOK`, serviço do Render do próprio Pedro). Rascunho: `setup-java` Temurin 21 com cache Maven; Validate, test e `jacoco:report`, package, `test -f` no JAR, `upload-artifact` de relatórios e JAR; job `deploy` com `needs` e condição de push na `main`. Desligar o auto-deploy do Render para não haver deploy duplo. A limpeza do Jenkinsfile (unir Build e Package, `archiveArtifacts`) foi descartada: remover o Jenkins ou mantê-lo só como registro da NP2.
5. **Testes de integração** com `MockMvc` ou `@SpringBootTest`, antes de mexer em endpoints, acesso e frontend. Incluir o teste de `ChamadoConsultaService.listarTodos`.
6. **Controle de acesso além de `/usuarios`:** decidir primeiro entre Spring Security completo e estender o `ControleAcessoInterceptor`, porque a escolha afeta os itens 5 e 7.
7. **Endpoints de status, técnico e histórico (US03 e US05)**, com DTOs e um `@RestControllerAdvice` centralizando o tratamento de exceções. "Meus chamados" depende de saber quem está logado (item 6).
8. **Frontend com boas práticas de UI/UX:** primeiro extrair CSS e JS do `dashboard.html` para `static/css` e `static/js`; depois menu fixo, feedback de sucesso e erro, validação de formulários, estados vazios e de carregamento, etiquetas de status e prioridade com cor mais texto, filtros, responsividade, acessibilidade (contraste, foco, `label`), CSS único com variáveis. Medir com Lighthouse.
9. **Banco persistente (PostgreSQL)** com Flyway (no lugar de `ddl-auto=update`) e perfis `dev` (H2) e `prod` (Postgres). Atenção: o Postgres gratuito do Render expira (cerca de 30 dias); avaliar Neon ou Supabase.

Extras menores, sem ordem: Dependabot, OpenAPI/Swagger, `@Valid` nos chamados.

Decisões já tomadas: o deploy fica no **Render**; o GitHub Pages foi descartado para a aplicação.
