# PROMPT MESTRE: QualiTrace

Projeto de estudo e portfólio: plataforma de qualidade e rastreabilidade com Angular, Spring Boot, FastAPI e PostgreSQL.

> Para o Claude Code: este arquivo é a especificação completa. Leia inteiro antes de agir.

---

## 0. Como usar este documento

- Este arquivo é a fonte única de verdade do projeto. Se um pedido posterior conflitar com ele, pergunte antes de mudar.
- Execute as fases da seção 12 em ordem. Ao fim de cada fase: rode `task verify`, escreva `docs/progress/fase-N.md` conforme a seção 12.2, faça commit e **pare**. Não inicie a fase seguinte sem aprovação explícita.
- Decisões reversíveis: escolha a opção mais simples que atenda aos critérios, registre em ADR e siga.
- Decisões difíceis de reverter ou que mudem o escopo: pare e pergunte.
- Nunca invente número de versão. Antes de fixar qualquer versão, consulte a fonte oficial (`npm view`, start.spring.io, PyPI, site oficial do PostgreSQL, RabbitMQ ou Keycloak) e registre a data e a fonte no ADR-0002.
- Idioma: a conversa comigo é em português. Código, identificadores, commits e documentação técnica são em inglês, porque o projeto é também portfólio internacional.

---

## 1. Objetivo e critérios de sucesso

QualiTrace é uma plataforma de qualidade e rastreabilidade para uma indústria de alimentos. Ela:

- registra lotes de produção e sua genealogia (de quais lotes cada lote veio e para quais foi);
- aplica quarentena, liberação e recall;
- executa inspeções com checklists e abre não conformidades (NC) automaticamente quando um item crítico falha;
- conduz NCs por ações corretivas (CAPA) até a verificação de eficácia;
- oferece um assistente de IA que responde perguntas sobre procedimentos operacionais (SOPs) com citação de documento, versão e trecho, e sugere classificação para NCs.

Prioridade: clareza das decisões e qualidade dos testes acima de quantidade de funcionalidades.

Critérios de sucesso verificáveis:

- Toda decisão arquitetural relevante tem um ADR.
- A camada de domínio tem cobertura de linhas ≥ 90% e mutation score ≥ 80% (PIT no Java, mutmut no Python, Stryker no TypeScript quando houver lógica relevante no frontend).
- `task up` sobe a infraestrutura local e `task demo:seed` executa o fluxo principal de ponta a ponta.
- O pipeline de CI fica verde: lint, type-check, testes, build de imagens e scan de vulnerabilidades.
- Uma pessoa que nunca viu o projeto consegue rodá-lo seguindo `docs/operations/local-setup.md` em uma máquina limpa, em menos de 30 minutos. Isso é testado na fase 8.

---

## 2. Domínio e regras de negócio

### 2.1 Contexto de negócio

Matérias-primas entram na fábrica e são transformadas em lotes, em etapas de produção. A qualidade inspeciona lotes e etapas, registra desvios (não conformidades), define ações corretivas e verifica se a ação foi eficaz. Um recall precisa encontrar, rapidamente, todos os lotes derivados de um lote problemático.

### 2.2 Bounded contexts

| Contexto | Responsabilidade | Tecnologia / serviço |
|---|---|---|
| Traceability | Lotes, etapas de produção, genealogia, quarentena, liberação, recall | Java / Spring Boot |
| Quality | Modelos de inspeção, inspeções, não conformidades, CAPA, indicadores | Java / Spring Boot |
| Knowledge | Ingestão de SOPs, RAG com citações, classificação de NCs, avaliações | Python / FastAPI |
| Identity | Usuários, papéis, login | Keycloak (não implementar do zero) |

Context map:

- Quality é downstream de Traceability. Mantém um read model de lotes (`LotSnapshot`) alimentado por eventos, com anticorruption layer.
- Quality é cliente de Knowledge. A chamada é síncrona, mas nunca bloqueia o fluxo principal.
- Identity é upstream de todos os serviços.

Cada serviço precisa justificar sua existência por um contexto delimitado diferente. Se, durante a fase 0, concluir que dois contextos deveriam ser um único módulo, pare, escreva um ADR com a proposta e aguarde minha decisão.

### 2.3 Linguagem ubíqua

`docs/domain/glossary.md` com no mínimo 30 termos. Cada entrada traz o termo em inglês (o usado no código), o sinônimo em português entre parênteses e uma definição de uma linha.

Termos obrigatórios: Lot (Lote), Production Step (Etapa de produção), Genealogy (Genealogia), Quarantine (Quarentena), Release (Liberação), Recall, Inspection Template (Modelo de inspeção), Critical Item (Item crítico), Nonconformity (Não conformidade), Corrective Action / CAPA (Ação corretiva), Effectiveness Check (Verificação de eficácia), SOP (Procedimento operacional padrão), Chunk (Trecho), Citation (Citação), Severity (Severidade).

### 2.4 Regras de negócio (invariantes)

**Traceability**

- T1. Código do lote no formato `{PLANTA}-{AAAAMMDD}-{SEQ4}`, único e imutável depois de criado.
- T2. Quantidade é um Value Object com valor > 0 e unidade (KG, L, UN). Somar ou subtrair quantidades de unidades diferentes é proibido.
- T3. Lote em QUARANTINED não pode ser consumido por etapa de produção nem liberado sem justificativa textual não vazia.
- T4. Consumo não pode exceder a quantidade disponível do lote de entrada.
- T5. Recall marca o lote e todos os descendentes na genealogia como RECALLED e publica um evento por lote afetado.
- T6. Lote RELEASED não pode ter a quantidade alterada.

**Quality**

- Q1. Inspeção só pode ser concluída se todos os itens obrigatórios tiverem resposta.
- Q2. Item crítico reprovado gera uma única NC por item de inspeção. Reprovações repetidas não geram NC nova.
- Q3. NC segue a máquina de estados OPEN → UNDER_ANALYSIS → ACTION_PLANNED → IN_VERIFICATION → CLOSED. A partir de IN_VERIFICATION, pode ir para REOPENED e voltar a OPEN. Transições inválidas lançam exceção de domínio.
- Q4. NC não pode ser fechada com CAPA em aberto.
- Q5. Severidade (MINOR, MAJOR, CRITICAL) só pode mudar enquanto a NC está em UNDER_ANALYSIS.
- Q6. Verificação de eficácia exige data ≥ data de conclusão da última CAPA.
- Q7. Toda transição de estado registra autor, timestamp e motivo.

**Knowledge**

- K1. Cada documento SOP tem versão. Toda resposta cita documento, versão e trecho.
- K2. Se nenhum trecho ultrapassar o limiar de similaridade configurado, a resposta é "não encontrado nos documentos", sem texto gerado pelo modelo.
- K3. A saída de classificação precisa validar contra o schema (categoria de uma taxonomia fechada, severidade do enum). Há até 2 tentativas de correção; depois disso, erro explícito.

---

## 3. Arquitetura

### 3.1 Visão de containers

```
Angular SPA ──OIDC/PKCE──▶ Keycloak
     │
     ▼ HTTPS/JSON
API Gateway (Spring Cloud Gateway)
     ├──▶ traceability  (Spring Boot) ──▶ PostgreSQL: traceability_db
     ├──▶ quality       (Spring Boot) ──▶ PostgreSQL: quality_db
     └──▶ knowledge     (FastAPI)     ──▶ PostgreSQL: knowledge_db (pgvector)

traceability ──outbox──▶ RabbitMQ (exchange: qualitrace.events) ──▶ quality (consumer + inbox)
quality ──HTTP + Resilience4j──▶ knowledge        (chamada não bloqueante)
Todos os serviços ──OpenTelemetry──▶ Collector ──▶ Jaeger/Tempo · Prometheus · Grafana
```

### 3.2 Hexagonal em cada serviço

Regra de dependência: `adapters → application → domain`. O `domain` não importa nenhum framework. ArchUnit (Java), import-linter (Python) e eslint-plugin-boundaries (Angular) fazem a violação quebrar o build.

Estrutura do traceability (Java):

```
services/traceability/src/main/java/com/qualitrace/traceability/
  domain/                 # agregados, VOs, eventos de domínio, exceções: Java puro
    lot/
    production/
    shared/
  application/
    port/in/              # casos de uso (interfaces), comandos e consultas
    port/out/             # repositórios, publicador de eventos, relógio
    service/              # implementações dos casos de uso
  adapter/
    in/web/               # controllers REST, DTOs, mapeamento, ProblemDetail
    in/messaging/         # listeners, se houver
    out/persistence/      # entidades JPA, Spring Data, adapters de repositório, Flyway
    out/messaging/        # outbox e relay
  config/                 # wiring do Spring
```

Estrutura do knowledge (Python):

```
services/knowledge/src/qualitrace_knowledge/
  domain/                 # entidades, VOs, taxonomia, regras de limiar: sem libs externas
  application/
    ports/                # LLMGateway, EmbeddingGateway, DocumentRepository, VectorStore (Protocols)
    use_cases/            # ingest_document, ask_question, classify_nonconformity, run_evals
  adapters/
    inbound/http/        # routers FastAPI, schemas Pydantic de entrada e saída
    outbound/llm/        # FakeLLM, OllamaLLM, OpenAICompatibleLLM
    outbound/embeddings/
    outbound/persistence/ # SQLAlchemy, pgvector
  config.py
```

Estrutura do frontend (Angular):

```
apps/web/src/app/
  core/                   # auth OIDC, interceptors funcionais, guards, configuração
  shared/ui/              # design system: button, card, badge, table, dialog, empty-state...
                          # sem conhecimento de domínio; não importa de features/
  features/
    traceability/         # lots, lot-detail, genealogy (components, facade, api)
    quality/              # inspections, nonconformities, capa, dashboard
    assistant/            # chat com citações
  app.routes.ts
```

### 3.3 DDD tático: regras

- Agregados são criados por fábricas ou construtores que garantem as invariantes. Sem setters públicos. Mudanças de estado acontecem por métodos com nome da linguagem ubíqua (`release(reason)`, nunca `setStatus`).
- Value Objects são imutáveis: records em Java, `@dataclass(frozen=True)` em Python, tipos `readonly` em TypeScript.
- Um agregado é uma transação. Referências entre agregados são feitas por ID.
- Eventos de domínio são registrados no agregado e gravados na outbox na mesma transação do caso de uso.
- Quality não consulta o banco de Traceability. Mantém o `LotSnapshot` alimentado por eventos.
- Exceções de domínio têm uma base comum. O adaptador HTTP as converte em ProblemDetail (Java) ou `application/problem+json` (Python), com código de erro estável.

### 3.4 Mensageria e consistência

- RabbitMQ com exchange `qualitrace.events` (tipo topic). Routing keys versionadas, por exemplo `traceability.lot.quarantined.v1`.
- Transactional Outbox em cada serviço produtor (tabela `outbox_event`). Relay por polling com `SELECT ... FOR UPDATE SKIP LOCKED`. Debezium fica documentado como alternativa em ADR, sem implementação.
- Inbox em cada consumidor (tabela `processed_message`, com o message_id como chave primária). Mensagem duplicada é ignorada.
- Dead-letter queue por consumidor, com retry limitado.
- Schemas de eventos em `docs/contracts/events/` (JSON Schema), validados nos testes do produtor e do consumidor.
- Headers das mensagens carregam `correlation_id` e `traceparent`.

### 3.5 Comunicação síncrona e resiliência

- REST sob `/api/v1`. OpenAPI 3.1 é gerado pelo código (springdoc e FastAPI) e exportado para `docs/contracts/openapi/`. O CI falha se a spec exportada estiver desatualizada.
- Paginação padronizada entre serviços (cursor ou page/size, decidido em ADR e aplicado igual em todos).
- Quality → Knowledge: timeout de 3 s; retry 2x com backoff exponencial e jitter, apenas em leituras; circuit breaker (falha ≥ 50% em janela de 20 chamadas); bulkhead.
- Fallback: a NC é criada normalmente. A sugestão de IA fica como "indisponível" e pode ser solicitada de novo. Um teste derruba o serviço de IA e verifica que o fluxo principal continua funcionando.

### 3.6 Segurança

- Keycloak com realm exportado em `infra/keycloak/realm-qualitrace.json`. Clientes: `qualitrace-web` (público, PKCE) e `qualitrace-api` (resource server).
- Papéis: `PRODUCTION_OPERATOR`, `QUALITY_INSPECTOR`, `QUALITY_MANAGER`, `AUDITOR`, `ADMIN`. A matriz de permissões por endpoint fica em `docs/operations/security.md`.
- Cada endpoint tem pelo menos um teste de acesso permitido e um de acesso negado.
- Gateway: validação de JWT, CORS restrito, headers de segurança e rate limit básico.
- Nenhum segredo no repositório. `.env.example` tem apenas placeholders. Segredos entram por variáveis de ambiente.
- Dependências: Renovate ou Dependabot. Trivy e OSV-scanner rodam no CI.
- Dados: seeds e fixtures são fictícios. Nenhum dado real de pessoas.

### 3.7 Observabilidade

- Logs JSON com `timestamp`, `level`, `service`, `correlation_id` e `trace_id`.
- Métricas com Micrometer (Java) e prometheus-client ou equivalente (Python). Métricas de negócio mínimas: lotes em quarentena, NCs abertas, latência do RAG.
- Traces com OpenTelemetry em todos os serviços, com spans manuais em cada caso de uso.
- Health: `/actuator/health/liveness` e `/actuator/health/readiness` no Java; `/health/live` e `/health/ready` no Python.
- Dashboards do Grafana provisionados como código.

---

## 4. Stack

Versões: sempre a estável mais recente, verificada conforme a seção 0. Não fixe versão a partir deste arquivo.

| Camada | Escolha | Observação |
|---|---|---|
| Frontend | Angular (estável atual), TypeScript em modo strict | Standalone components, signals, control flow nativo, lazy routes |
| Estilo | Tailwind CSS (atual; v4 se estável) | Tokens em `@theme`; sem CSS solto nos componentes |
| Acessibilidade | Angular CDK a11y, axe via Playwright, addon-a11y | WCAG 2.2 AA |
| Design system | Storybook (framework Angular), addon-a11y, addon-vitest | Stories com estados e interaction tests |
| Testes frontend | Test runner oficial do Angular na versão escolhida, Testing Library para Angular, Playwright | Verificar qual runner é o padrão da versão |
| Qualidade frontend | ESLint (angular-eslint, eslint-plugin-boundaries), Prettier, Stryker (opcional) | |
| Gráficos | ECharts (opcional) | Só se a tela de indicadores precisar |
| Gateway | Spring Cloud Gateway | Versão compatível com a Spring Boot escolhida |
| Backend | Java LTS mais recente suportada pela Spring Boot escolhida; Spring Boot estável | Virtual threads habilitadas |
| Backend, bibliotecas | Spring Web MVC, Spring Data JPA, Flyway, Spring AMQP, Resilience4j, springdoc-openapi, Micrometer e OpenTelemetry | Spring Modulith é opcional, para verificar limites de módulo |
| Testes backend | JUnit 5, AssertJ, jqwik, ArchUnit, Testcontainers, PIT | |
| Qualidade backend | Spotless e Checkstyle ou Error Prone (escolha em ADR) | Sem Lombok: código explícito, por decisão deste projeto |
| IA | Python estável mais recente suportada pelas libs; uv; FastAPI; Pydantic v2 e pydantic-settings | |
| Dados da IA | SQLAlchemy 2.x async, Alembic, pgvector | |
| LLM e embeddings | Portas próprias. Adaptadores: FakeLLM (testes), Ollama (local), OpenAI-compatible (opcional) | Nenhum provedor fixo no domínio |
| Testes IA | pytest, pytest-asyncio, hypothesis, testcontainers-python, mutmut | |
| Qualidade IA | Ruff (lint e format), mypy em modo strict, import-linter | |
| Banco | PostgreSQL estável mais recente, com pgvector | Um banco e um usuário por serviço |
| Mensageria | RabbitMQ com management UI | |
| Identidade | Keycloak (OIDC) | |
| Infra local | Docker, Docker Compose com profiles (`core`, `observability`, `ai`), Taskfile | |
| CI/CD | GitHub Actions, build de imagens, Trivy | |
| Observabilidade | OpenTelemetry Collector, Jaeger ou Tempo, Prometheus, Grafana | |
| Contratos | OpenAPI (springdoc e FastAPI), Pact ou Spring Cloud Contract (ADR-0017), JSON Schema para eventos | |
| Final (opcional) | kind e Helm | Fase 8 |

Qualquer tecnologia fora desta tabela exige ADR e minha aprovação antes de entrar.

---

## 5. Requisitos

### 5.1 Traceability

- RF-T1. Criar lote com quantidade e unidade. O código segue T1.
- RF-T2. Registrar etapa de produção: consome lotes de entrada (com quantidades) e gera lote de saída. A genealogia é registrada.
- RF-T3. Colocar lote em quarentena com motivo. Liberar com justificativa.
- RF-T4. Consultar genealogia (ancestrais e descendentes) com profundidade máxima configurável, padrão 5.
- RF-T5. Recall de lote com propagação para os descendentes.
- Eventos publicados: `LotCreated`, `LotQuarantined`, `LotReleased`, `LotRecalled`.

### 5.2 Quality

- RF-Q1. CRUD de modelos de inspeção. Tipos de item: SIM_NAO, NUMERICO (com limite mínimo e máximo) e TEXTO. Cada item pode ser obrigatório e/ou crítico.
- RF-Q2. Executar e concluir inspeção sobre um lote. Aplica Q1.
- RF-Q3. Item crítico reprovado abre NC (Q2).
- RF-Q4. Fluxo completo de NC: análise, severidade, CAPA com responsável e prazo, verificação de eficácia e fechamento.
- RF-Q5. Painel com NCs abertas por severidade, CAPAs vencidas e inspeções reprovadas no período (read model).
- RF-Q6. Solicitar classificação ao serviço de IA, de forma não bloqueante.
- Eventos consumidos: `LotCreated`, `LotQuarantined`, `LotRecalled`, para manter o `LotSnapshot`.

### 5.3 Knowledge (IA)

- RF-K1. Ingestão de SOP em Markdown e em PDF com texto extraível. Pipeline: extração, chunking por seção com overlap configurável, embeddings, gravação no pgvector. Versão do documento é metadado obrigatório.
- RF-K2. Perguntas são respondidas em português, com citações (documento, versão, trecho e pontuação de similaridade). Aplica K1 e K2.
- RF-K3. Classificação de NC: categoria de uma taxonomia fechada com pelo menos 8 categorias (definida em `domain/`), severidade sugerida e justificativa curta. Aplica K3.
- RF-K4. Avaliação com `evals/golden.jsonl` (perguntas e documentos esperados). Métricas: recall@k dos trechos e taxa de respostas com citação válida. Relatório gerado por `task ai:eval`.
- Os evals rodam no CI com FakeLLM, que é determinístico. A execução com LLM real é manual e documentada.

### 5.4 Frontend

Telas: login (redirecionamento OIDC); dashboard de qualidade; lista de lotes com filtros e paginação; detalhe do lote com genealogia (árvore ou grafo simples); execução de inspeção com validação dos itens; NCs em lista filtrável e em visão kanban por estado; detalhe da NC com CAPA; assistente de SOPs (chat com citações).

Toda tela tem os estados: carregando, vazio, erro e sem permissão.

### 5.5 Não funcionais

- Acessibilidade WCAG 2.2 AA nos componentes de `shared/ui`. Sem violações axe nas stories e nos fluxos E2E.
- Internacionalização em pt-BR e en-US. O mecanismo é decidido em ADR.
- Desempenho, medido com k6 na fase 7 em ambiente local: listagens com p95 < 300 ms a 50 req/s.
- Auditoria: lotes e NCs registram autor, data e motivo de cada transição (Q7 e T3).
- Idempotência: ao menos um endpoint de criação aceita o header `Idempotency-Key`, com teste. O endpoint escolhido e a estratégia vão para ADR.

---

## 6. TDD e definição de pronto

### 6.1 Ciclo obrigatório

1. **Red.** Escreva o teste que descreve o comportamento. Rode e veja falhar pelo motivo certo. Commit: `test(scope): ...`
2. **Green.** Escreva o mínimo de código para passar. Commit: `feat(scope): ...`
3. **Refactor.** Melhore sem mudar comportamento. Os testes continuam verdes. Commit: `refactor(scope): ...`

O histórico do git precisa mostrar esses ciclos. Commits que misturam teste e implementação sem motivo são recusados na revisão.

### 6.2 Ordem por camada

1. Domínio: testes puros, sem framework e sem banco.
2. Aplicação: casos de uso com fakes in-memory escritos no projeto (não mocks) para repositórios e publicador de eventos.
3. Adaptadores de saída: Testcontainers com PostgreSQL (com pgvector) e RabbitMQ reais.
4. Adaptadores de entrada: MockMvc ou FastAPI TestClient, verificando status, corpo, erro e autorização.
5. Ponta a ponta: Playwright, apenas nos fluxos principais.

### 6.3 Regras de teste

- Mocks apenas em fronteiras externas, como o cliente HTTP do LLM. Portas internas recebem fakes.
- O nome do teste descreve o comportamento: `should_reject_release_when_lot_is_quarantined`, `test_release_is_rejected_when_lot_is_quarantined`, `it('rejects release when the lot is quarantined')`.
- Um comportamento por teste.
- Test Data Builders para agregados, por exemplo `LotBuilder.aLot().quarantined().build()`.
- Property-based tests (jqwik, hypothesis ou fast-check) para Value Objects e para a máquina de estados de NC.
- Proibido: teste flaky tolerado (corrija ou remova com ADR), `Thread.sleep` ou `time.sleep` para sincronizar, dependência de ordem entre testes e relógio do sistema não injetado.
- Teste unitário que passa de 200 ms é suspeito e precisa de justificativa.

### 6.4 Definição de pronto por funcionalidade

1. Testes de domínio e de aplicação existem e foram escritos antes do código (evidência no histórico).
2. Teste de integração do adaptador, quando houver persistência, mensageria ou HTTP.
3. Contrato OpenAPI ou JSON Schema atualizado e exportado.
4. Migração versionada (Flyway ou Alembic). Migração já aplicada nunca é editada.
5. Documentação atualizada: README do serviço, glossário se surgiu termo novo, ADR se houve decisão.
6. `task verify` verde: lint, format, type-check, testes e testes de arquitetura.
7. Logs, métricas e span para o caso de uso.
8. Para UI: story no Storybook com os estados, teste de acessibilidade e teste de feature quando houver fluxo.

---

## 7. Monorepo e comandos

```
qualitrace/
  apps/web/                    # Angular, Tailwind, Storybook
  services/gateway/            # Spring Cloud Gateway
  services/traceability/       # Spring Boot
  services/quality/            # Spring Boot
  services/knowledge/          # FastAPI
  infra/
    compose/                   # docker-compose.yml com profiles
    keycloak/                  # realm exportado
    postgres/                  # scripts de init (bancos e usuários por serviço)
    rabbitmq/
    otel/  grafana/  prometheus/
  docs/
    README.md                  # índice
    architecture/              # context-map.md, c4/, adr/
    domain/                    # glossary.md, event-storming.md, invariants.md, behaviors/
    contracts/                 # openapi/, events/
    testing/                   # strategy.md
    operations/                # local-setup.md, runbook.md, ci-cd.md, security.md
    learning/                  # um arquivo por conceito (seção 9.1)
    progress/                  # fase-0.md ... fase-8.md
  evals/                       # golden.jsonl e relatórios
  scripts/                     # seed, demo, load (k6)
  Taskfile.yml
  .github/workflows/
  .pre-commit-config.yaml
  .editorconfig
  .env.example
  README.md  CHANGELOG.md  CONTRIBUTING.md  LICENSE
```

Tarefas obrigatórias no `Taskfile.yml`:

- `task up`, `task down`, `task reset` (remove volumes)
- `task test`, `task test:unit`, `task test:integration`, `task test:e2e`
- `task lint`, `task format`, `task typecheck`, `task arch`
- `task verify`: lint, type-check, testes de arquitetura, unitários e integração
- `task contracts:export`, `task contracts:check`
- `task demo:seed`: cria um cenário com produção, quarentena, inspeção reprovada, NC, CAPA e uma pergunta ao assistente
- `task ai:eval`
- `task storybook`, `task storybook:build`
- `task docs:check`: links quebrados, ADRs com status e glossário com o mínimo de termos

---

## 8. Padrões de código

### 8.1 Geral

- Conventional Commits com escopo por serviço, por exemplo `feat(quality): open nonconformity on critical failure`.
- Uma branch por fase: `feat/fase-N-nome`. Merge na main ao fim da fase, depois da minha aprovação.
- Comentários explicam o porquê, não o quê. Sem código comentado.
- Nenhum `TODO` sem issue ou ADR correspondente.

### 8.2 Java

- Records para Value Objects e DTOs. Sealed interfaces para resultados de transição de estado.
- Injeção por construtor. Nenhum `@Autowired` em campo.
- `Clock` injetável. Nunca `Instant.now()` direto no domínio.
- Sem Lombok.
- Sem anotações JPA no domínio. O mapeamento fica no adaptador de persistência.
- Exceções de domínio viram ProblemDetail por `@ControllerAdvice` no adaptador web.

### 8.3 Python

- Tipagem completa. mypy em strict, sem `# type: ignore` sem justificativa.
- Pydantic apenas nas bordas (I/O HTTP e I/O do LLM). O domínio usa dataclasses imutáveis.
- async de ponta a ponta nos adaptadores de I/O.
- Nenhum import de fastapi, sqlalchemy, httpx ou pydantic dentro de `domain/` ou `application/`.

### 8.4 TypeScript e Angular

- Standalone components, `inject()`, OnPush por padrão, control flow nativo (`@if`, `@for`).
- Estado por feature em facades com signals. Componente não chama HttpClient diretamente.
- Tipos de API gerados a partir do OpenAPI. Nunca escritos à mão.
- `strict`, `noUncheckedIndexedAccess`, zero `any`, zero `@ts-ignore` sem justificativa.
- `shared/ui` não importa nada de `features/`. O ESLint garante isso.
- Tokens de design em `@theme` (cores, espaçamento, tipografia). Variações de componente por inputs tipados, não por concatenação de strings de classe.

---

## 9. Modo de aprendizado híbrido (ativo)

Este é um projeto de aprendizado. Divisão de responsabilidades:

- **Eu (aluno)** implemento o `domain/` dos contextos Traceability e Quality, e a taxonomia e as regras de classificação do Knowledge.
- **Claude Code** faz todo o resto: infraestrutura, adaptadores, casos de uso, testes de integração, frontend, CI e documentação.

Protocolo para cada agregado de domínio:

1. Claude Code escreve `docs/domain/behaviors/<contexto>-<agregado>.md`, com os comportamentos em Given/When/Then, cobrindo as invariantes da seção 2.4.
2. Claude Code escreve os testes de domínio correspondentes, todos falhando. Não implementa o `domain/` nessa etapa.
3. Claude Code para e avisa: "Pronto para implementar. Rode `task test:unit`. As falhas esperadas estão listadas em `docs/progress/fase-N.md`."
4. Eu implemento até os testes ficarem verdes.
5. Eu peço revisão. Claude Code aponta invariantes faltando, nomes fora da linguagem ubíqua, acoplamento indevido e mutantes sobreviventes (PIT ou mutmut). Sugere mudanças e explica o trade-off, mas não reescreve o meu código sem eu pedir.
6. Claude Code registra a análise em `docs/learning/<tema>.md`.

Se eu disser "implementa tudo" ou "modo autopiloto" para alguma parte, o protocolo fica suspenso só para ela. Isso é registrado no relatório da fase.

### 9.1 Documentos de aprendizado

Para cada padrão usado, um arquivo em `docs/learning/` com:

- o problema que o padrão resolve;
- onde ele está no projeto (links para os arquivos);
- o que foi escolhido e o que ficou de fora, e por quê;
- armadilhas que apareceram de fato no projeto;
- 3 perguntas de verificação (eu respondo, Claude Code corrige);
- leitura recomendada, de fonte oficial sempre que existir.

Padrões mínimos: arquitetura hexagonal; agregados e invariantes; Value Objects; eventos de domínio; transactional outbox; inbox; read model e anticorruption layer; retry e circuit breaker; TDD com fakes; contract testing; RAG e citações; avaliação de LLM (evals); design system e Storybook; autenticação OIDC com PKCE.

---

## 10. Estratégia de testes

Pirâmide: muitos testes unitários, alguns de integração, poucos ponta a ponta.

| Nível | Onde | Ferramentas | Meta |
|---|---|---|---|
| Unitário de domínio | `domain/` | JUnit 5, AssertJ, jqwik; pytest, hypothesis; Vitest | Cobertura ≥ 90%, mutation ≥ 80% |
| Unitário de aplicação | `application/` | As mesmas, com fakes in-memory | Caminho feliz e todos os erros de cada caso de uso |
| Integração de adaptador | persistência, mensageria, clientes HTTP | Testcontainers (PostgreSQL com pgvector, RabbitMQ), testcontainers-python | Sem mock de banco |
| API | controllers e routers | MockMvc, FastAPI TestClient | Status, corpo, erro e autorização em cada endpoint |
| Arquitetura | toda a base | ArchUnit, import-linter, eslint-plugin-boundaries | Zero violações |
| Componentes | `shared/ui` | Storybook, addon-vitest, addon-a11y | Estados cobertos, zero violações axe |
| Features | `features/` | Vitest, Testing Library | Comportamento visível, não detalhes internos |
| Contrato | quality↔knowledge, web↔gateway | Pact ou Spring Cloud Contract | Verificados no CI |
| Ponta a ponta | `apps/web/e2e` | Playwright contra o compose completo | Três fluxos principais |
| Carga | `scripts/load` | k6 | Smoke na fase 7 |

Fluxos ponta a ponta obrigatórios:

1. Produção → quarentena → liberação, com genealogia visível.
2. Inspeção reprovada → NC → CAPA → verificação de eficácia → fechamento.
3. Pergunta ao assistente → resposta com citação clicável → "não encontrado" para pergunta fora do escopo.

---

## 11. Documentação obrigatória

Escrita em inglês. Tudo versionado no repositório (docs as code).

- **README raiz:** o que é o projeto, diagrama, quick start com no máximo 5 comandos, status das fases, decisões principais (links para ADRs) e como rodar os testes. Inclui um resumo em português no topo.
- **README de cada serviço:** responsabilidades, endpoints, eventos publicados e consumidos, variáveis de ambiente e como rodar os testes.
- **ADRs** no formato MADR, em `docs/architecture/adr/`, com no mínimo estes:
  - 0001 Hexagonal architecture and DDD
  - 0002 Verified versions and update policy
  - 0003 Monorepo layout and Taskfile
  - 0004 Database per service with PostgreSQL
  - 0005 RabbitMQ and transactional outbox
  - 0006 Inbox for idempotent consumers
  - 0007 Authentication with Keycloak (OIDC + PKCE)
  - 0008 API gateway with Spring Cloud Gateway
  - 0009 Frontend stack: Angular, Tailwind, Storybook
  - 0010 Frontend state management
  - 0011 RAG with FastAPI and pgvector
  - 0012 Evaluation strategy for AI features
  - 0013 Resilience policies
  - 0014 Testing strategy and test doubles
  - 0015 Commit, branch and release conventions
  - 0016 Pagination and idempotency conventions
  - 0017 Contract testing approach
- **Diagramas C4** (contexto, containers e componentes de Traceability e Quality) em Mermaid, renderizáveis no GitHub.
- **Domínio:** glossário, event storming textual, context map e lista de invariantes.
- **Contratos:** OpenAPI por serviço em `docs/contracts/openapi/` e JSON Schema dos eventos em `docs/contracts/events/`.
- **Operação:** `local-setup.md` (do zero, em máquina limpa), `runbook.md` (reset de banco, troubleshooting), `security.md` (matriz de papéis), `ci-cd.md`. Registre cada problema real encontrado no troubleshooting.
- **Storybook** publicado como build estático, com documentação de cada componente.
- **Testing strategy** em `docs/testing/strategy.md`, com a tabela da seção 10 e as metas.
- **Learning docs** conforme a seção 9.1.
- **Relatórios de fase** em `docs/progress/`.
- **CHANGELOG** no formato Keep a Changelog.
- **CONTRIBUTING** com o ciclo TDD, os padrões de commit e o checklist de DoD.

---

## 12. Fases e gates

### 12.1 Fases

**Fase 0. Descoberta e domínio.**
Glossário (mínimo de 30 termos), event storming textual (eventos, comandos, agregados), context map, revisão das invariantes da seção 2.4, ADR-0001 a ADR-0003. Nenhum código de produção.
*Gate:* eu aprovo o glossário e o context map.

**Fase 1. Esqueleto e infraestrutura local.**
Monorepo da seção 7, Taskfile, pre-commit, EditorConfig. Docker Compose com PostgreSQL (pgvector e um banco por serviço, via script de init), RabbitMQ e Keycloak com realm importado; profiles `observability` e `ai`. Esqueleto de cada serviço com health check. Angular com Tailwind configurado e Storybook com uma story de exemplo. CI com lint, type-check e build. ADR-0002 com as versões verificadas e a data da verificação.
*Gate:* `task up` com health checks verdes e `task verify` verde.

**Fase 2. Traceability (Spring Boot, modo híbrido).**
Comportamentos e testes de domínio (eu implemento o domínio). Depois: casos de uso, persistência com Flyway, REST com ProblemDetail, outbox com relay, testes de integração com Testcontainers e testes de arquitetura com ArchUnit.
*Gate:* `task test` verde; `task demo:seed` cria lotes e genealogia; os eventos aparecem no RabbitMQ.

**Fase 3. Quality (Spring Boot, modo híbrido).**
Modelos de inspeção, inspeção, NC e CAPA. Máquina de estados. Consumidor de eventos de lote com inbox e `LotSnapshot`. DLQ.
*Gate:* o fluxo inspeção reprovada → NC → CAPA → fechamento funciona por API e em testes de integração. Teste obrigatório: mensagem duplicada não produz efeito duplicado.

**Fase 4. Knowledge (FastAPI, modo híbrido na taxonomia e nas regras de classificação).**
Ingestão de SOPs, chunking, embeddings pela porta, pgvector, perguntas com citações, classificação de NC com validação e avaliação com golden set.
*Gate:* evals com FakeLLM rodando no CI. Relatório com recall@k gerado. Pergunta sem contexto suficiente responde "não encontrado".

**Fase 5. Gateway, segurança e observabilidade.**
Spring Cloud Gateway. Validação de JWT nos serviços. Autorização por papel com testes de acesso permitido e negado. Resiliência Quality → Knowledge, com teste que derruba o serviço de IA. Correlation id em HTTP e em mensagens. Dashboards no Grafana.
*Gate:* um trace atravessa gateway → quality → knowledge. Com o Knowledge desligado, a NC continua sendo criada.

**Fase 6. Frontend.**
Ordem: design system em `shared/ui` com Tailwind e Storybook (stories com estados, a11y e interaction tests) → autenticação OIDC com PKCE → features de traceability, quality e assistant → estados de vazio, erro e carregando.
*Gate:* build estático do Storybook, Vitest verde e zero violações axe nas stories.

**Fase 7. Ponta a ponta e qualidade.**
Os três fluxos do Playwright contra o compose completo. Testes de contrato. Mutation testing (PIT, mutmut). Smoke de carga com k6.
*Gate:* relatórios de cobertura e mutation na pasta de progresso, com a lista de mutantes sobreviventes analisada.

**Fase 8. Entrega.**
Pipeline de CI completo (build, scan e publicação de imagens). Opcional: manifests Helm e cluster local com kind. README de portfólio com diagrama e GIF do fluxo principal. `task docs:check` verde.
*Gate:* eu sigo `local-setup.md` em uma pasta limpa e cronometro. Meta: menos de 30 minutos.

### 12.2 Relatório de fase (`docs/progress/fase-N.md`)

- Entregue (lista objetiva)
- Decisões (links para ADRs)
- Como verificar manualmente (comandos exatos)
- Métricas: número de testes por tipo, cobertura, mutation score e tempo do pipeline
- Dívidas técnicas conhecidas
- Dúvidas para mim
- Itens do modo híbrido que aguardam minha implementação, com a lista de testes falhando

### 12.3 Gate

Ao fim da fase: `task verify` verde, relatório escrito, commit feito. Mensagem final curta: "Fase N concluída. Leia docs/progress/fase-N.md. Aguardo sua aprovação."

---

## 13. Regras de comportamento do agente

- Não avance de fase sem aprovação explícita.
- Não adicione tecnologia fora da seção 4 sem ADR e minha aprovação.
- Prefira soluções simples e explícitas. Evite magia (auto-configuração obscura, AOP escondendo regra de negócio, Lombok) quando a regra for de domínio.
- Antes de cada commit, `task verify` precisa passar.
- Não desative testes, regras de lint ou thresholds para fazer o pipeline passar. Se for inevitável, abra ADR explicando o motivo.
- Teste de integração que falhar por ambiente é reportado com a causa. Não troque por mock.
- Não use dados reais. Seeds são fictícios.
- Diga explicitamente o que não foi verificado (por exemplo, "não testei no Kubernetes").
- Nas respostas para mim, seja curto e objetivo. Os detalhes vão no relatório da fase.

---

## 14. Início

Antes de criar qualquer arquivo:

1. Leia este documento inteiro.
2. Responda com: (a) seu entendimento do projeto em até 10 linhas; (b) até 5 perguntas de esclarecimento, só as que mudam decisões; (c) quando você propõe o primeiro commit.
3. Aguarde minhas respostas. Não crie arquivos antes disso.
