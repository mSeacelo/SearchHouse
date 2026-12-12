# LEIAME — SearchHouse

**SISTEMA:** SearchHouse (RepúbliK): conecta calouros e repúblicas de João Monlevade
**CLIENTE:** Gabriel Neres, república Kalango
**EQUIPE:** Marcelo Henrique dos Santos, Arthur Silva Santos
**DISCIPLINA:** CSI410 — Engenharia de Software II — 2026/2 — UFOP/ICEA

Todos os dados do sistema são fictícios (RN07).

## Acesso e instalação

- Repositório: https://github.com/mSeacelo/SearchHouse
- Release: v1.0 — https://github.com/mSeacelo/SearchHouse/releases/tag/v1.0
- Execução local (comando único): `docker compose up --build`

**Requisitos:** Docker com Docker Compose v2 (Docker Desktop no Windows/macOS) e Git. Portas livres: 3000 (interface), 8080 (API) e 5432 (banco). Cerca de 2 GB de disco para as imagens.

**Passo a passo**

1. `git clone https://github.com/mSeacelo/SearchHouse.git`
2. `cd SearchHouse`
3. `cp .env.example .env` (Windows PowerShell: `Copy-Item .env.example .env`)
4. `docker compose up --build` e aguarde o back-end mostrar `Started SearchHouseApplication`.
5. Abra http://localhost:3000.

O banco é criado e carregado com dados fictícios (`db/*.sql`) só na **primeira** subida do volume. Para recomeçar do zero: `docker compose down -v` e depois `docker compose up --build`.

**Problema conhecido no Linux:** se o build falhar ao baixar imagens por causa de credenciais do Docker, deixe `~/.docker/config.json` só com `{"auths": {}}` e rode de novo.

**Configuração (arquivo `.env`)**

| Variável | Padrão | Para quê |
| --- | --- | --- |
| `DB_PASSWORD` | `postgres` | senha do banco local |
| `RESERVA_PRAZO_HORAS` | `48` | prazo da reserva de vaga em horas (RN05); muda sem alterar código (C01) |

## Como executar os testes

- Comando: `cd backend && mvn verify` (não precisa de banco nem de Docker; requer Java 21 e Maven)
- Cobertura: depois do comando, abra `backend/target/site/jacoco/index.html`
- Front-end: `cd frontend && npm ci && npm run build`
- Pipeline: https://github.com/mSeacelo/SearchHouse/actions (o resumo da cobertura aparece em cada execução)

## Como testar o sistema

**Histórias implementadas**

- H01: cadastrar república e vagas
- H04: reservar horário de visita
- H07: reservar vaga com prazo de expiração
- [completar com as histórias do incremento 2]

**Mudança implementada:** [Mxx — resumo da mudança confirmada pelo professor]

**Roteiro sugerido para o avaliador**

1. **H01:** no menu "Repúblicas", clique em "Cadastrar república", preencha nome, descrição, valor mensal e número de vagas (de 1 a 30) e salve. A república aparece na lista com todas as vagas disponíveis. Tente salvar com 0 vagas ou valor 0 para ver a validação.
2. **H04:** abra "Visitas", escolha um horário livre e um estudante e reserve. Tente reservar o mesmo horário de novo: o sistema recusa (horário já reservado).
3. **H07:** abra uma república com vaga disponível (por exemplo, República Kalango), reserve uma vaga para um estudante e confira a data de expiração (agora + `RESERVA_PRAZO_HORAS`). Tente reservar a mesma vaga para outro estudante: o sistema recusa. Use "Cancelar reserva" para liberar a vaga.
4. **Mudança:** [passos para ver a mudança funcionando]

**Dados fictícios disponíveis**

- Estudantes: 8 cadastrados (por exemplo, Mariana Costa Oliveira, Gabriel Ferreira Santos)
- Repúblicas: Kalango (2 vagas livres), Toca do Lobo (1 vaga livre), Ninho (sem vagas)
- Horários de visita: 7 horários na República Kalango, 4 livres

## Limitações conhecidas

- O telefone dos estudantes ainda aparece em `GET /api/estudantes`; o módulo contato (ADR-003, C02) não foi implementado (M05, adiada).
- H05 (deferir ou recusar visita) saiu do escopo a pedido do cliente: a confirmação é feita por telefone (M03).
- Não há login: qualquer usuário vê e altera os dados.
- A tarefa que libera reservas vencidas supõe uma única instância do back-end (ADR-004).
- [completar]

## Contato

[e-mails institucionais dos integrantes]
