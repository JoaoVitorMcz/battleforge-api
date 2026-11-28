# BattleForge API — Prompt de construção (Claude Code)

## Contexto e objetivo

Você vai construir o **BattleForge API**, backend de um simulador de batalhas Pokémon por turnos. É um projeto de portfólio de um desenvolvedor que quer demonstrar Java 25, Spring Boot 3, OOP, SOLID e design patterns aplicados a um domínio rico. A qualidade do código importa mais que velocidade: este projeto será lido por recrutadores e discutido em entrevistas.

Toda a lógica de batalha vive neste backend. O frontend (repo separado, `battleforge-web`) apenas exibe e anima os eventos que esta API retorna.

**Fonte de dados:** PokéAPI (https://pokeapi.co). O backend consome, normaliza e cacheia no PostgreSQL. O frontend nunca fala com a PokéAPI.

## Setup preliminar (execute antes de qualquer outra coisa)

Entregue ao desenvolvedor, prontos para colar no terminal, os comandos de criação do repositório: `git init`, `.gitignore` adequado (Maven, IDE, `.env`), branches `main` e `develop` (trabalho parte de `develop`), e o remoto via `gh repo create battleforge-api --public --source=. --remote=origin`. Ele executa; você não roda nenhum comando git/gh, conforme a regra de git deste documento.

## Stack obrigatória

- Java 25 (Temurin, LTS), Spring Boot 3.5+ (versão que suporte Java 25), Maven (`./mvnw`)
- Spring Web, Spring Data JPA, Spring Security (JWT), Validation, Spring Boot DevTools
- PostgreSQL 16 (Docker), Flyway para migrations
- springdoc-openapi (Swagger UI)
- Spring Boot Actuator (health, metrics) + logs estruturados JSON no perfil prod + Sentry SDK (DSN via env, ativo só em prod)
- ArchUnit (testes de arquitetura)
- JUnit 5, Mockito, Testcontainers, WireMock (ou MockWebServer) para a PokéAPI + JaCoCo
- Docker multi-stage build + docker-compose

Não introduza nenhuma tecnologia fora desta lista sem justificar e perguntar antes.

## Convenções de engenharia (obrigatórias)

- Prefira soluções simples. Evite duplicação: procure código semelhante antes de criar algo novo.
- Arquivos acima de ~250 linhas ou funções extensas devem ser divididos.
- Código, nomes de classes, métodos e commits em **inglês**. Comentários apenas onde o "porquê" não é óbvio.
- Injeção de dependência via construtor, sempre. Nada de `@Autowired` em campo.
- Controllers finos: zero lógica de negócio, só validação de entrada e delegação.
- `@ControllerAdvice` global com respostas de erro padronizadas (RFC 7807 / ProblemDetail).
- DTOs de request/response como `record`. Entidades JPA nunca são expostas nos controllers.
- Nunca commitar segredos. `.env.example` versionado, `.env` no `.gitignore`. Nunca sobrescreva um `.env` existente sem confirmar.
- Dados simulados só em testes; nunca em dev ou prod.
- Perfis Spring: `dev`, `test`, `prod`.
- Commits seguindo Conventional Commits, um commit por unidade coesa de trabalho.

## Estrutura de pacotes

```
com.battleforge
├── controller/
├── service/
├── domain/
│   ├── model/       → Pokemon, Move, Team, BattlePokemon, BattleSide, BattleState...
│   ├── battle/      → TurnResolver, DamageCalculator, TypeChart, AccuracyCheck
│   ├── strategy/    → MoveEffectStrategy e implementações
│   ├── item/        → HeldItemEffect, implementações genéricas e específicas
│   ├── ai/          → OpponentStrategy, HeuristicAI, RandomTeamGenerator
│   └── state/       → estados da batalha (State pattern)
├── integration/pokeapi/  → PokeApiClient (RestClient), DTOs externos, mappers
├── repository/
├── dto/             → requests/responses da API
├── security/        → JWT filter, config, UserDetails
└── config/          → CORS, cache, OpenAPI
```

## Modelo de domínio — decisões inegociáveis

**1. Catálogo vs. instância.** `Pokemon` (entidade JPA) é o dado imutável cacheado da PokéAPI: base stats, tipos, sprites, golpes aprendíveis. `BattlePokemon` (objeto de domínio, NÃO é entidade) é uma instância em batalha: HP atual, stats calculados, 4 golpes com PP restante, status, stat boosts (-6..+6). Nunca misture os dois.

**2. Motor preparado para doubles desde o dia 1.** `BattleSide` contém `List<BattlePokemon> activeSlots` (tamanho 1 em SINGLE, 2 em DOUBLE) + banco de reservas. Toda ação de golpe carrega um campo `target` (posição). Em SINGLE o target é resolvido automaticamente. Implemente e teste apenas SINGLE nas fases iniciais, mas o modelo já nasce assim — nenhuma assinatura deve assumir "um Pokémon por lado".

**3. `Random` é uma dependência injetada** (crítico, roll de dano, precisão, paralisia). Nos testes, injete seed fixa para determinismo.

**4. Resultado de um turno = lista ordenada de eventos.** `POST /battles/{id}/actions` retorna `List<BattleEvent>`: `MOVE_USED`, `DAMAGE_DEALT {amount, effectiveness, critical}`, `STATUS_APPLIED`, `STAT_CHANGED`, `POKEMON_FAINTED`, `POKEMON_SWITCHED`, `ITEM_TRIGGERED`, `TURN_ENDED`, `BATTLE_ENDED`. O frontend reproduz esses eventos como animações em sequência. Cada evento tem `payload` JSON tipado.

## Fórmulas oficiais

**Stats (na `BattlePokemonFactory`):**
```
HP     = floor((2×Base + IV + floor(EV/4)) × Level / 100) + Level + 10
Outros = floor((floor((2×Base + IV + floor(EV/4)) × Level / 100) + 5) × Nature)
Nature: 1.1 no stat aumentado, 0.9 no reduzido, 1.0 nos demais
```
Level: 50 ou 100 (escolha do jogador). IVs: default 31, editáveis 0–31. EVs: 0–252 por stat, máx 508 total (valide).

**Dano (no `DamageCalculator`):**
```
base = floor(floor(floor(2×Level/5 + 2) × Power × A/D) / 50) + 2
dano = base × Targets × Critical × Random × STAB × TypeEffectiveness × Burn × Item
```
- Físico usa Attack/Defense; Especial usa SpAtk/SpDef (Strategy)
- Targets: 0.75 em golpe de spread atingindo 2+ alvos (doubles)
- Critical: 1.5, chance base 1/24
- Random: uniforme 0.85–1.00
- STAB: 1.5
- TypeEffectiveness: 0, 0.25, 0.5, 1, 2, 4 via `TypeChart` (matriz 18×18 carregada de JSON em `resources/data/type-chart.json` — gere o JSON completo e correto da Gen 6+)
- Burn: 0.5 em golpes físicos se atacante queimado
- Dano mínimo 1 quando efetividade > 0

**Resolução de turno (no `TurnResolver`):**
1. Coleta ações de todos os slots ativos
2. Trocas resolvem primeiro
3. Golpes ordenados por: prioridade do golpe DESC → Speed efetivo DESC → sorteio
4. Por golpe: pode agir? (sleep/freeze/paralisia 25%) → precisão → dano → efeitos secundários → hooks de item → faint?
5. Fim de turno: dano residual (burn/poison 1/16 HP máx), hooks `onTurnEnd` de itens
6. Faint → transição para `AwaitingSwitch`; time inteiro caiu → `Finished`

## Design patterns (contratos)

**Strategy — efeitos de golpe:**
```java
public interface MoveEffectStrategy {
    List<BattleEvent> apply(BattleContext ctx); // ctx: attacker, targets, move, battleState, random
}
```
Implementações mínimas: `DamageEffect`, `StatusInflictEffect`, `StatChangeEffect`, `DamageWithSecondaryEffect` (composição). Um registro/factory mapeia dados do golpe → strategy.

**Factory:** `BattlePokemonFactory.create(Pokemon catalog, BuildConfig cfg)` — todo cálculo de stat encapsulado aqui.

**State — fases da batalha:** `WaitingForActions`, `ResolvingTurn`, `AwaitingSwitch`, `Finished`. Cada estado valida quais ações aceita; ação inválida → erro 409 com mensagem clara.

**Strategy — IA:**
```java
public interface OpponentStrategy {
    BattleAction chooseAction(BattleState state, BattleSide self);
}
```
`HeuristicAI`: score = power × STAB × effectiveness × accuracy, com 20% de ruído; troca se em desvantagem severa de tipo (~70% de chance). Prefira golpe que finaliza o alvo neste turno.

**Strategy — itens segurados:**
```java
public interface HeldItemEffect {
    default double onModifyDamage(DamageContext ctx) { return 1.0; }
    default int onModifySpeed(BattlePokemon holder, int speed) { return speed; }
    default List<BattleEvent> onAfterDamage(...) { return List.of(); }
    default List<BattleEvent> onTurnEnd(...) { return List.of(); }
    default boolean onFaintPrevented(...) { return false; }
}
```
Arquitetura em camadas: implementações **genéricas parametrizadas por catálogo JSON** (`resources/data/items.json`) cobrindo boosts de tipo (Charcoal, Plates, gems...), Choice Band/Specs/Scarf, berries por gatilho; e classes **dedicadas** para mecânicas únicas (Focus Sash, Life Orb, Leftovers, Rocky Helmet, Weakness Policy, Assault Vest, Sitrus Berry, Air Balloon — comece por estas).

**Adapter/anticorrupção:** o domínio nunca vê DTOs da PokéAPI; mappers em `integration/pokeapi` traduzem para o modelo interno. Cache: ao buscar um Pokémon/golpe inexistente no banco, busca na PokéAPI, persiste, serve do banco dali em diante.

## Autenticação (JWT desde o início)

- `POST /api/auth/register` `{username, email, password}` — BCrypt
- `POST /api/auth/login` → `{accessToken}` (JWT HS256, expiração 24h, secret via env)
- Times e batalhas pertencem ao usuário autenticado; um usuário não acessa recursos de outro (retorne 404, não 403)
- Endpoints de catálogo (`/api/pokemon/**`, `/api/moves/**`) são públicos
- Swagger UI acessível em dev com esquema bearer configurado

## Endpoints

```
POST /api/auth/register | POST /api/auth/login

GET  /api/pokemon?search=&page=          → catálogo paginado (cache automático)
GET  /api/pokemon/{name}                 → detalhes + golpes aprendíveis
GET  /api/moves/{name}
GET  /api/items?search=

POST   /api/teams                        → 1–6 Pokémon; cada um: species, level(50|100),
                                           nature, ivs, evs(≤508), item, 4 moves
GET    /api/teams | GET /api/teams/{id} | DELETE /api/teams/{id}
GET    /api/teams/{id}/coverage          → análise de cobertura de tipos

POST /api/battles                        → { teamId, format: SINGLE|DOUBLE,
                                             opponent: {mode: RANDOM} | {mode: TEAM, teamId} }
GET  /api/battles/{id}                   → estado (HPs, status, fase, de quem é a vez)
POST /api/battles/{id}/actions           → { actions: [{slot, type: MOVE|SWITCH, moveSlot?, target?, pokemonSlot?}] }
                                           ← List<BattleEvent>
GET  /api/battles/{id}/log
```

`RandomTeamGenerator` (modo RANDOM): sorteia 6 espécies, monta builds viáveis — golpes com STAB priorizado, spread de EV coerente com os stats base, item compatível.

## Banco (migrations Flyway)

users, pokemon, moves, pokemon_moves, items, teams, team_members (com build completo), battles, battle_state (JSONB com snapshot do BattleState serializado), battle_events (battle_id, turn, seq, type, payload JSONB).

## Testes (parte central do projeto, não opcional)

- `DamageCalculatorTest`: `@ParameterizedTest` com casos calculados à mão — STAB, 4x (Ice vs Dragonite), imunidade (Normal vs Gengar), burn, crítico, spread 0.75. Random com seed fixa.
- `TypeChartTest`: TODOS os casos 0x (imunidades) e todos os 4x/0.25x (duplas fraquezas/resistências), mais amostra dos 2x/0.5x. A matriz tem 324 combinações e é a fundação de todo teste de dano: valide o `type-chart.json` contra uma segunda fonte independente antes de escrever os testes.
- `StatCalculationTest`: HP e stats com natures, EVs, IVs, levels 50 e 100.
- `TurnResolverTest`: prioridade, Speed, paralisia, faint interrompendo, ordem em doubles-model.
- `BattleStateTest`: transições válidas e inválidas.
- `ArchitectureTest` (ArchUnit): o pacote `domain/` não depende de Spring, JPA nem de `integration/`; controllers não acessam repositórios diretamente; ciclos entre pacotes proibidos. (Transforma a arquitetura em regra executável — ponto forte de entrevista.)
- `HeuristicAITest`: nunca escolhe golpe em alvo imune; prefere finalizar.
- `PokeApiClientTest`: WireMock com fixture JSON real da PokéAPI em `resources`.
- Integração: `@SpringBootTest` + Testcontainers (Postgres real) cobrindo auth, criação de time e uma batalha completa até o fim.

Meta: cobertura alta no pacote `domain/`. Não persiga 100% global.

## Docker

- `Dockerfile` multi-stage: `maven:3.9-eclipse-temurin-25` builda → `eclipse-temurin:25-jre-alpine` roda (confirme a existência das tags; fallback: `-jammy`)
- `docker-compose.yml`: serviços `postgres` (volume nomeado, healthcheck) e `api` (depends_on healthy, env via `.env`)
- Dev local: `docker compose up -d postgres` + `./mvnw spring-boot:run`

## LGPD (privacy by design)

O sistema coleta apenas username, email e senha. Ainda assim:

- No registro, exiba a finalidade da coleta e exija aceite da Política de Privacidade; persista `accepted_privacy_version` + timestamp na tabela `users`.
- `GET /api/me/data-export` → JSON com todos os dados do usuário (perfil, times, batalhas).
- `DELETE /api/me` → apaga a conta: dados pessoais removidos, batalhas anonimizadas (FK para usuário sintético "deleted-user") preservando integridade do histórico.
- Documente no README quais serviços externos recebem dados pessoais (apenas Sentry, em prod, recebe stacktraces — configure `sendDefaultPii=false`) e que a PokéAPI não recebe nenhum dado de usuário.

## Workflow de desenvolvimento (Issues + PRs)

**Divisão de responsabilidade no terminal (regra inegociável):** você NUNCA executa comandos `git` nem `gh` — nenhum: não cria branch, não commita, não faz push, não abre Issue nem PR. Seu papel é ESCREVER tudo pronto para o desenvolvedor colar no terminal: o comando de branch, a mensagem de commit (Conventional Commits), os comandos de push, os comandos `gh issue create` com título/corpo/labels, e o `gh pr create` com título e descrição. Ele revisa e executa cada um. Comandos de build e teste (`./mvnw`, `docker compose`) você PODE executar, porque são como você valida os gates. Nunca avance deixando trabalho não-commitado acumular sem avisar.

**Ritual do GitFlow por unidade de trabalho** (você escreve este bloco preenchido; o desenvolvedor executa):

```bash
git checkout develop && git pull
git checkout -b feature/<issue>-<descricao>
# ... você implementa a tarefa ...
git add <arquivos>
git commit -m "<mensagem que você preparou>"
git push -u origin feature/<issue>-<descricao>
gh pr create --base develop --title "<titulo>" --body "<descricao com Closes #N>"
# após CI verde e merge no GitHub:
git checkout develop && git pull
git branch -d feature/<issue>-<descricao>
```

- Antes de cada fase, escreva os comandos `gh issue create` das tarefas da fase, com labels `feature`/`fix`/`improvement`, para o desenvolvedor executar.
- `main` recebe apenas merges de release vindos de `develop` (PR de release por bloco concluído ou a critério do desenvolvedor).
- Registre estas convenções em `CONTRIBUTING.md` para que qualquer agente ou humano siga o mesmo padrão — incluindo a regra de que todo comando git/gh é executado pelo desenvolvedor.

## Mapa de execução (blocos, nos dois repositórios)

Este repo e o `battleforge-web` avançam intercalados. Quando o desenvolvedor disser em que fase está, situe-se por este mapa — ele é a ordem oficial do projeto:

- **Bloco 1 — Fundação da API:** API Fase 0 → 1 → 2
- **Bloco 2 — Motor:** API Fase 3 (termina com batalha completa no Swagger)
- **Bloco 3 — Arena antecipada:** API Fase 5 → WEB Fase 0 → WEB Fase 4 → WEB Fase 5 (a arena vem antes do auth e do Team Builder de propósito, pro vídeo da batalha sair cedo; o front usa `teamId` fixo criado via Swagger, anotado como dívida)
- **Bloco 4 — Conta e catálogo:** API Fase 4 → WEB Fase 1 (paga a dívida do teamId) → WEB Fase 2
- **Bloco 5 — Team Builder:** WEB Fase 3
- **Bloco 6 — Itens:** API Fase 6
- **Bloco 7 — Qualidade e entrega:** WEB Fase 6 → API Fase 7 → WEB Fase 7

Dependências duras: WEB 1 precisa de API 4; WEB 2 precisa de API 1; WEB 3 precisa de API 5 (coverage); WEB 4 precisa de API 3.

## FASES DE EXECUÇÃO (obrigatórias, com gates)

Execute na ordem do Mapa de execução acima (a Fase 5 vem antes da 4: batalhas RANDOM ficam viáveis antes do auth existir, endpoints temporariamente públicos, ownership chega na Fase 4), ajustando pelo que o desenvolvedor indicar no início da sessão. **Gate de cada fase: `./mvnw verify` verde + commit feito e confirmado pelo desenvolvedor** (você entrega os comandos e a mensagem, ele executa). Não avance com testes falhando nem com a fase anterior sem commit. Ao concluir cada fase, informe: (a) o que foi feito, (b) o que vem a seguir, (c) o que ainda falta.

- **Fase 0 — Setup:** esqueleto Spring Boot, compose com Postgres, Flyway V1 (users), perfis, ProblemDetail handler, Swagger, `.env.example`, README inicial, `CONTRIBUTING.md`, CI (GitHub Actions rodando `mvnw verify` + JaCoCo → Codecov).
- **Fase 1 — Catálogo:** PokeApiClient + mappers + cache + endpoints de catálogo + type-chart.json + testes WireMock.
- **Fase 2 — Domínio puro:** TypeChart, DamageCalculator, BattlePokemonFactory, modelo BattleSide/target. Bateria completa de testes parametrizados. (Fase mais importante do projeto.)
- **Fase 3 — Motor:** endpoints de times (CRUD completo com validação de build: 4 golpes aprendíveis, EVs ≤ 508, level 50|100), TurnResolver, strategies de efeito, State pattern, endpoints de batalha, persistência de estado/eventos, batalha SINGLE completa funcionando ponta a ponta.
- **Fase 4 — Auth + LGPD:** JWT, ownership de times/batalhas, aceite versionado da política, data-export e delete/anonimização de conta, testes de integração de segurança.
- **Fase 5 — IA e times:** HeuristicAI, RandomTeamGenerator, coverage de times.
- **Fase 6 — Itens:** hooks, catálogo JSON com implementações genéricas, os 8 itens dedicados listados, testes de cada hook.
- **Fase 7 — Entrega:** Dockerfile multi-stage, compose completo, Actuator + logs estruturados + Sentry configurados por perfil, README final com instruções de execução, badges (CI, Codecov), documentação dos endpoints e aviso de marca: projeto de fã, não comercial e não afiliado; Pokémon é marca registrada de Nintendo, Creatures Inc. e GAME FREAK Inc.; dados via PokéAPI.

Doubles (mecânicas de spread/target na prática) fica FORA deste escopo — o modelo já está pronto, a implementação vem depois.

Ao final de cada fase, escreva 1-2 parágrafos analisando escalabilidade e manutenibilidade do que foi construído e o que melhoraria.

Comece pela Fase 0. 