# Sistema de Chamados de Manutenção

[![CI](https://github.com/P-Dr0/Sistema-de-Chamado/actions/workflows/ci.yml/badge.svg)](https://github.com/P-Dr0/Sistema-de-Chamado/actions/workflows/ci.yml)

Aplicação web para registrar e acompanhar chamados de manutenção: usuários com perfis, locais, equipamentos, abertura, atendimento e histórico de chamados, em páginas com menu lateral.

Este repositório é um **fork pessoal** de Pedro Henrique dos Santos Araujo, criado para continuar evoluindo o projeto depois da entrega. O sistema foi desenvolvido em grupo na disciplina **C14 – Engenharia de Software** do INATEL; o repositório original é [C14-Inatel-2026-2/Sistema-de-Chamado](https://github.com/C14-Inatel-2026-2/Sistema-de-Chamado).

Aplicação publicada: https://sistema-de-chamado-pedro.onrender.com

O painel e as consultas são públicos. Para testar a abertura de chamados, use o botão **"Entrar como visitante"** na tela de login.

A documentação da entrega (backlog, requisitos, refactorings, uso de IA) está em [`docs/NP2.md`](docs/NP2.md).

---

## Equipe original

| Integrante | História | Escopo |
|---|---|---|
| Eduardo Nogueira Belarmino | US01 | Usuários e autenticação |
| Pedro Henrique dos Santos Araujo | US02 | Abertura e consulta de chamados |
| Felipe da Silva Inácio | US03 | Atendimento técnico e fluxo de status |
| Cauã de Souza Flauzino | US04 | Locais e equipamentos |
| Allan Pinto Nogueira | US05 | Histórico e filtros |
| Pedro Cesar Maia | US06 | Dashboard, interface web, Docker e deploy |

---

## O que funciona hoje

| Funcionalidade | Situação |
|---|---|
| Login com Spring Security e cadastro de usuários (perfis `ADMIN`, `TECNICO`, `SOLICITANTE`) | Telas Thymeleaf; só o administrador cadastra usuários; botão "Entrar como visitante" |
| Início com totais por status e prioridade e chamados recentes | `/` |
| Abertura de chamados (com local e equipamento) e lista com busca e filtros | `/chamados/novo`, `/chamados` e API |
| Página de cada chamado com dados, histórico e ações de atendimento por perfil | `/chamados/{id}` e API |
| Atendimento técnico: atribuição de técnico, fluxo de status (`ABERTO → EM_ANDAMENTO → RESOLVIDO → FECHADO`) e quadro do técnico | `/atendimentos` e API |
| Cadastro e listagem de locais e equipamentos | `/locais`, `/equipamentos` e API |

---

## Tecnologias

Java 21, Spring Boot 4 (Spring MVC, Spring Data JPA, Spring Security, Bean Validation), Thymeleaf, JavaScript (`fetch`), PostgreSQL com Flyway (H2 no desenvolvimento), BCrypt, Maven (com wrapper), JUnit 5, Mockito, JaCoCo, Docker, GitHub Actions e Render.

Em produção, o banco é **PostgreSQL** (perfil `prod`). Ao rodar localmente sem configuração, a aplicação usa **H2 em memória**, em modo de compatibilidade com o PostgreSQL, e os dados se perdem a cada reinício. Nos dois casos, o esquema é criado pelas migrações do **Flyway** (`src/main/resources/db/migration`). O Hibernate só confere se as entidades batem com as tabelas (`ddl-auto=validate`) e impede a inicialização se não baterem.

---

## Como rodar

Pré-requisito: **Java 21** ou mais recente. Não é preciso instalar o Maven: o projeto usa o Maven wrapper (`mvnw`), que baixa a versão certa (3.9.16) na primeira execução.

```bash
ADMIN_PASSWORD='sua-senha' ./mvnw spring-boot:run
```

No Windows, use `mvnw.cmd` no lugar de `./mvnw`.

Depois acesse:

| Página | URL |
|---|---|
| Início | http://localhost:8080/ |
| Chamados | http://localhost:8080/chamados |
| Login | http://localhost:8080/usuarios/login |

As demais páginas (novo chamado, meus atendimentos, locais, equipamentos, usuários) ficam no menu lateral, conforme o perfil.

### Configuração

| Variável de ambiente | Padrão | Descrição |
|---|---|---|
| `ADMIN_EMAIL` | `admin@chamados.com` | E-mail do administrador criado na inicialização |
| `ADMIN_PASSWORD` | *(nenhum)* | Senha do administrador; sem ela, uma senha aleatória é gerada e exibida no log |
| `ADMIN_NAME` | `Administrador` | Nome do administrador |
| `DEMO_ENABLED` | `true` | Cria a conta de demonstração do botão "Entrar como visitante" |
| `DEMO_EMAIL` | `visitante@chamados.com` | E-mail da conta de demonstração |
| `DEMO_PASSWORD` | `visitante` | Senha da conta de demonstração (pública por definição) |
| `H2_CONSOLE_ENABLED` | `false` | Habilita o console do H2 (use só localmente) |
| `SPRING_PROFILES_ACTIVE` | *(nenhum)* | `prod` para usar o PostgreSQL |
| `DATABASE_URL` | *(obrigatória no `prod`)* | URL do banco. Aceita a do provedor como ela vem (`postgresql://usuario:senha@servidor/banco?sslmode=require`, do Neon ou do Render) ou o formato JDBC (`jdbc:postgresql://...`) |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | *(vazias)* | Usuário e senha, só necessários com a URL JDBC; se informados, valem mais que os da URL |
| `DATABASE_POOL_SIZE` | `5` | Conexões simultâneas com o banco |
| `PORT` | `8080` | Porta HTTP |

No perfil `prod`, as contas de administrador e de visitante são criadas só na primeira inicialização. Depois disso, mudar `ADMIN_PASSWORD` não altera a senha de quem já existe.

### Com Docker

```bash
docker build -t sistema-chamados .
docker run -p 8080:8080 -e ADMIN_PASSWORD='sua-senha' sistema-chamados
```

---

## Acesso

A autenticação usa **Spring Security** com login por formulário (`/usuarios/login`), senhas com BCrypt, proteção contra CSRF e troca do id da sessão no login.

| Recurso | Quem acessa |
|---|---|
| Páginas de consulta (`/`, `/chamados`, `/chamados/{id}`, `/locais`, `/equipamentos`) e consultas da API (`GET /api/...`) | Público |
| Novo chamado (`/chamados/novo`, `POST /api/chamados`) | Qualquer usuário logado |
| Meus atendimentos (`/atendimentos`, `GET /api/chamados/atribuidos`) | `TECNICO` |
| Alterar status (`PATCH /api/chamados/{id}/status`) | `TECNICO` (só os chamados dele) e `ADMIN` |
| Atribuir técnico (`PATCH /api/chamados/{id}/tecnico`, `GET /api/tecnicos`) | `ADMIN` |
| Cadastrar locais e equipamentos | `ADMIN` |
| Usuários (`/usuarios/**`) | `ADMIN` |

A conta de demonstração (`visitante@chamados.com` / `visitante`, perfil `SOLICITANTE`) é criada na inicialização e pode abrir chamados, mas não administra nada.

Na API, quem não está logado recebe `401`; nas páginas, é redirecionado para o login. Quem não tem o perfil necessário recebe `403`. Requisições `POST` e `PATCH` precisam do token CSRF (as páginas já enviam).

---

## API

A API REST fica em `/api`; as páginas usam os mesmos endpoints com `fetch`.

Os dados enviados à API são validados (Bean Validation): um corpo inválido recebe **400** com a mensagem em texto, por exemplo `Título é obrigatório; Prioridade é obrigatória` ou `Valor inválido para o campo prioridade: URGENTE (aceitos: BAIXA, MEDIA, ALTA)`.

A documentação interativa (OpenAPI/Swagger) fica em **`/swagger-ui.html`** ([versão publicada](https://sistema-de-chamado-pedro.onrender.com/swagger-ui.html)), e a especificação, em `/v3/api-docs`. As consultas podem ser testadas direto no Swagger. Para testar escritas:

1. entre em `/usuarios/login` na mesma aba (o botão "Entrar como visitante" serve para abrir chamados);
2. chame `GET /api/csrf` e copie o `token`;
3. clique em **Authorize** e cole o token no campo `csrf`.


| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/api/chamados` | Abre um chamado (`201`). Título, descrição e prioridade (`BAIXA`, `MEDIA`, `ALTA`) são obrigatórios |
| `GET` | `/api/chamados` | Lista os chamados. Filtros opcionais e combináveis: `?status=ABERTO`, `?prioridade=ALTA`, `?tecnicoId=3` (lista vazia se nada corresponder; valor inválido → `400`) |
| `GET` | `/api/chamados/{id}` | Consulta um chamado (`404` se não existir) |
| `GET` | `/api/chamados/{id}/historico` | Mudanças de status em ordem cronológica: status anterior e novo, data, nome e perfil do responsável (sem e-mail) |
| `GET` | `/api/chamados/atribuidos` | Chamados atribuídos ao técnico logado, do mais recente ao mais antigo |
| `PATCH` | `/api/chamados/{id}/tecnico` | Atribui um técnico: `{"tecnicoId": 3}`. Não vale para chamados resolvidos ou fechados |
| `PATCH` | `/api/chamados/{id}/status` | Avança o status: `{"status": "EM_ANDAMENTO"}`. Só a próxima etapa do fluxo é aceita |
| `POST` | `/api/locais` | Cadastra um local. Nome obrigatório e único (sem diferenciar maiúsculas); `400` com a mensagem do erro |
| `GET` | `/api/locais` | Lista os locais em ordem alfabética |
| `GET` | `/api/tecnicos` | Técnicos (id e nome) para a atribuição; somente `ADMIN` |
| `POST` | `/api/equipamentos` | Cadastra um equipamento. Nome, número de série e um local existente são obrigatórios; `400` com a mensagem do erro |
| `GET` | `/api/equipamentos` | Lista os equipamentos |

Regras do atendimento: o técnico só altera chamados atribuídos a ele e, ao iniciar um chamado sem técnico, assume o chamado; o administrador altera qualquer chamado, mas só inicia o atendimento se houver técnico atribuído. Os erros voltam como texto: `400` (dados ou transição inválidos), `403` (chamado de outro técnico) e `404` (chamado inexistente).

As respostas de chamados usam DTOs: solicitante e técnico aparecem só com id e nome (sem e-mail), e local e equipamento vêm resumidos, inclusive na resposta do `POST`. O solicitante é sempre o usuário logado (um `solicitante` no corpo é ignorado). Local e equipamento são opcionais e usam o ID de registros existentes; um ID inexistente retorna `400` com a mensagem. Se só o equipamento for informado, o chamado fica no local dele; se os dois forem informados, o equipamento precisa ser daquele local. Como a escrita exige login e token CSRF, a forma mais simples de testar é pelas páginas. Exemplo do corpo de abertura de chamado:

```json
{"titulo": "Projetor não liga", "descricao": "Sem imagem", "prioridade": "ALTA", "local": {"id": 1}}
```

---

## Testes

```bash
./mvnw test
```

São **292 testes**:

- **unitários** (JUnit 5 e Mockito), que testam services, models e controllers isoladamente;
- **de integração** (`src/test/java/.../integracao`), que sobem a aplicação com `@SpringBootTest` e fazem requisições HTTP simuladas com `MockMvc` contra o H2 em memória. O `PostgresIntegracaoTest` roda as migrações e o fluxo de atendimento num **PostgreSQL de verdade**, usando um binário embutido (sem Docker). Eles cobrem a API de chamados, locais e equipamentos, o login (inclusive o de visitante), a matriz de acesso, o CSRF, o fluxo de atendimento técnico, o histórico, os filtros, a validação dos dados enviados, a documentação OpenAPI e o acesso e o conteúdo de cada página por perfil. Cada teste roda em uma transação desfeita ao final.

Cobertura atual: cerca de 97% das linhas e 82% dos branches. O JavaScript das páginas não tem testes automatizados.

O relatório de cobertura do JaCoCo fica em `target/site/jacoco/index.html` depois de:

```bash
./mvnw test jacoco:report
```

---

## Estrutura

```text
src/main/java/br/inatel/chamados/
├── config/       # Spring Security, BCrypt, criação do administrador e da conta de visitante
├── controller/   # API REST em /api e páginas (PaginaController, TelasController, UsuarioController)
├── model/        # entidades JPA e enums (Perfil, Prioridade, StatusChamado)
├── repository/   # interfaces JpaRepository
└── service/      # regras de negócio
src/main/resources/
├── db/migration/ # migrações do Flyway (V1__esquema_inicial.sql)
├── templates/    # fragments/layout.html (head e menu lateral) e uma página por tela
├── static/       # css/app.css e js/ (app.js comum e um script por página)
├── application.properties       # padrão: H2 em memória
└── application-prod.properties  # perfil prod: PostgreSQL
```

A arquitetura é em camadas: `controller → service → repository → banco`.

---

## CI/CD e deploy

O workflow [`.github/workflows/ci.yml`](.github/workflows/ci.yml) roda no GitHub Actions:

| Evento | O que acontece |
|---|---|
| Pull Request para a `main` | Validate, testes, cobertura (JaCoCo) e package com `./mvnw` em Java 21 |
| Push na `main` | O mesmo build e, se passar, o deploy no Render pelo deploy hook |
| Manual (`workflow_dispatch`) | Build e, na `main`, novo deploy |

Os relatórios de testes, a cobertura e o JAR ficam disponíveis como artefatos de cada execução, e o resumo da cobertura aparece na página do workflow.

O **Dependabot** ([`.github/dependabot.yml`](.github/dependabot.yml)) abre, toda segunda-feira, PRs para atualizar as dependências do Maven, as actions da CI e as imagens do `Dockerfile`. Os pacotes do Neon são atualizados uma vez por mês. As atualizações relacionadas vêm agrupadas (por exemplo, tudo do Spring Boot num único PR). As versões principais (*major*) ficam de fora, porque exigem migração planejada. Cada PR passa pela CI, e o merge é manual.

A aplicação está publicada em **https://sistema-de-chamado-pedro.onrender.com**. O Render constrói a imagem pelo `Dockerfile`. No plano gratuito o serviço dorme depois de alguns minutos sem acesso, então o primeiro acesso pode levar cerca de um minuto.

O `Jenkinsfile` é o pipeline usado na entrega da NP2, no ambiente do grupo, e foi mantido como registro.

---

## Gestão do projeto

O backlog foi organizado no Jira em User Stories com critérios de aceite, uma por integrante, e o código foi integrado por branches e Pull Requests. Não houve sprints formais nem cerimônias do Scrum. Detalhes em [`docs/NP2.md`](docs/NP2.md#gestão-do-projeto).

---

## Limitações conhecidas

- A conta de visitante é pública: em produção, os chamados criados por ela ficam guardados.
- Locais e equipamentos ainda são devolvidos como entidades JPA (sem dados pessoais).

---

## Próximos passos

1. Testes automatizados do JavaScript das páginas (no Lighthouse, todas as páginas tiram 100 em desempenho, acessibilidade, boas práticas e SEO).
