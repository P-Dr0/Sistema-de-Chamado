# Sistema de Chamados de Manutenção

[![CI](https://github.com/P-Dr0/Sistema-de-Chamado/actions/workflows/ci.yml/badge.svg)](https://github.com/P-Dr0/Sistema-de-Chamado/actions/workflows/ci.yml)

Aplicação web para registrar e acompanhar chamados de manutenção: usuários com perfis, locais, equipamentos, abertura e consulta de chamados, e um dashboard com indicadores.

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
| Abertura e consulta de chamados | API REST e dashboard |
| Cadastro e listagem de locais e equipamentos | API REST e dashboard |
| Dashboard com totais por status e prioridade e chamados recentes | `/` e `/dashboard` |
| Atendimento técnico: atribuição de técnico, fluxo de status (`ABERTO → EM_ANDAMENTO → RESOLVIDO → FECHADO`) e lista de chamados do técnico | API REST (ainda sem tela no dashboard) |
| Histórico de alterações (quem mudou o status e quando) e filtros de chamados | API REST (ainda sem tela no dashboard) |

---

## Tecnologias

Java 21, Spring Boot 4 (Spring MVC, Spring Data JPA, Spring Security, Bean Validation), Thymeleaf, JavaScript (`fetch`), H2 em memória, BCrypt, Maven (com wrapper), JUnit 5, Mockito, JaCoCo, Docker, GitHub Actions e Render.

O banco é **H2 em memória**: os dados se perdem a cada reinício. O driver do PostgreSQL está no `pom.xml`, mas ainda não é usado.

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
| Dashboard | http://localhost:8080/ |
| Login | http://localhost:8080/usuarios/login |
| Usuários (somente `ADMIN`) | http://localhost:8080/usuarios |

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
| `PORT` | `8080` | Porta HTTP |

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
| Dashboard (`/`, `/dashboard`) e consultas (`GET /chamados`, `/chamados/{id}/historico`, `/locais`, `/equipamentos`) | Público |
| Abrir chamado (`POST /chamados`) | Qualquer usuário logado |
| Chamados atribuídos a mim (`GET /chamados/atribuidos`) | `TECNICO` |
| Alterar status (`PATCH /chamados/{id}/status`) | `TECNICO` (só os chamados dele) e `ADMIN` |
| Atribuir técnico (`PATCH /chamados/{id}/tecnico`) | `ADMIN` |
| Cadastrar locais e equipamentos | `ADMIN` |
| Usuários (`/usuarios/**`) | `ADMIN` |

A conta de demonstração (`visitante@chamados.com` / `visitante`, perfil `SOLICITANTE`) é criada na inicialização e pode abrir chamados, mas não administra nada.

Na API, quem não está logado recebe `401`; quem não tem o perfil necessário recebe `403`. Requisições `POST` precisam do token CSRF (o dashboard já envia).

---

## API

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/chamados` | Abre um chamado (`201`). Título, descrição e prioridade (`BAIXA`, `MEDIA`, `ALTA`) são obrigatórios |
| `GET` | `/chamados` | Lista os chamados. Filtros opcionais e combináveis: `?status=ABERTO`, `?prioridade=ALTA`, `?tecnicoId=3` (lista vazia se nada corresponder; valor inválido → `400`) |
| `GET` | `/chamados/{id}` | Consulta um chamado (`404` se não existir) |
| `GET` | `/chamados/{id}/historico` | Mudanças de status em ordem cronológica: status anterior e novo, data, nome e perfil do responsável (sem e-mail) |
| `GET` | `/chamados/atribuidos` | Chamados atribuídos ao técnico logado, do mais recente ao mais antigo |
| `PATCH` | `/chamados/{id}/tecnico` | Atribui um técnico: `{"tecnicoId": 3}`. Não vale para chamados resolvidos ou fechados |
| `PATCH` | `/chamados/{id}/status` | Avança o status: `{"status": "EM_ANDAMENTO"}`. Só a próxima etapa do fluxo é aceita |
| `POST` | `/locais` | Cadastra um local. Nome obrigatório e único (sem diferenciar maiúsculas); `400` com a mensagem do erro |
| `GET` | `/locais` | Lista os locais em ordem alfabética |
| `POST` | `/equipamentos` | Cadastra um equipamento. Nome, número de série e um local existente são obrigatórios; `400` com a mensagem do erro |
| `GET` | `/equipamentos` | Lista os equipamentos |

Regras do atendimento: o técnico só altera chamados atribuídos a ele e, ao iniciar um chamado sem técnico, assume o chamado; o administrador altera qualquer chamado, mas só inicia o atendimento se houver técnico atribuído. Os erros voltam como texto: `400` (dados ou transição inválidos), `403` (chamado de outro técnico) e `404` (chamado inexistente).

Os vínculos do chamado com solicitante, local e equipamento são opcionais e usam o ID de registros existentes; um ID inexistente retorna `400`. Como a escrita exige login e token CSRF, a forma mais simples de testar é pelo dashboard. Exemplo do corpo de abertura de chamado:

```json
{"titulo": "Projetor não liga", "descricao": "Sem imagem", "prioridade": "ALTA", "local": {"id": 1}}
```

---

## Testes

```bash
./mvnw test
```

São **221 testes**:

- **unitários** (JUnit 5 e Mockito), que testam services, models e controllers isoladamente;
- **de integração** (`src/test/java/.../integracao`), que sobem a aplicação com `@SpringBootTest` e fazem requisições HTTP simuladas com `MockMvc` contra o H2 em memória. Eles cobrem a API de chamados, locais e equipamentos, o login (inclusive o de visitante), a matriz de acesso, o CSRF, o fluxo de atendimento técnico, o histórico, os filtros e a renderização do dashboard. Cada teste roda em uma transação desfeita ao final.

Cobertura atual: cerca de 95% das linhas e 82% dos branches.

O relatório de cobertura do JaCoCo fica em `target/site/jacoco/index.html` depois de:

```bash
./mvnw test jacoco:report
```

---

## Estrutura

```text
src/main/java/br/inatel/chamados/
├── config/       # Spring Security, BCrypt, criação do administrador e da conta de visitante
├── controller/   # REST (chamados, locais, equipamentos) e páginas (dashboard, usuários)
├── model/        # entidades JPA e enums (Perfil, Prioridade, StatusChamado)
├── repository/   # interfaces JpaRepository
└── service/      # regras de negócio
src/main/resources/
├── templates/    # dashboard.html, login.html, usuarios.html, usuario-form.html
├── static/       # css/ (dashboard, style, usuarios) e js/dashboard.js
└── application.properties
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

A aplicação está publicada em **https://sistema-de-chamado-pedro.onrender.com**. O Render constrói a imagem pelo `Dockerfile`. No plano gratuito o serviço dorme depois de alguns minutos sem acesso, então o primeiro acesso pode levar cerca de um minuto.

O `Jenkinsfile` é o pipeline usado na entrega da NP2, no ambiente do grupo, e foi mantido como registro.

---

## Gestão do projeto

O backlog foi organizado no Jira em User Stories com critérios de aceite, uma por integrante, e o código foi integrado por branches e Pull Requests. Não houve sprints formais nem cerimônias do Scrum. Detalhes em [`docs/NP2.md`](docs/NP2.md#gestão-do-projeto).

---

## Limitações conhecidas

- Dados em memória (H2), perdidos a cada reinício.
- O `GET /chamados` público mostra nome e e-mail do solicitante (dados de demonstração; DTOs vão resolver).
- Atendimento técnico, histórico e filtros só têm API; a tela no dashboard vem com as melhorias de UI/UX.
- O JSON dos chamados devolve as entidades JPA diretamente (sem DTOs).

---

## Próximos passos

1. DTOs nas respostas da API.
2. Melhorias de UI/UX no dashboard.
3. Banco persistente (PostgreSQL) com migrações.
