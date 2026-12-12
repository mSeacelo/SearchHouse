# LEIAME — SearchHouse

**SISTEMA:** SearchHouse (RepúbliK): conecta calouros e repúblicas de João Monlevade
**CLIENTE:** Gabriel Neres, república Kalango
**EQUIPE:** Marcelo Henrique dos Santos (Arthur Silva Santos participou até a Etapa 3 e trancou a disciplina)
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
| `RESERVA_PRAZO_HORAS_SEM_LUGAR` | `72` | prazo da reserva de vaga (RN05) para estudante sem lugar para morar (M07) |
| `RESERVA_PRAZO_HORAS_COM_LUGAR` | `24` | prazo da reserva de vaga (RN05) para estudante que já tem lugar para morar (M07) |

Mudar esses valores não exige alterar código (cenário C01).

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

**Mudança implementada:** M07: o prazo da reserva de vaga passa a depender da categoria do estudante. Quem não tem lugar para morar recebe 72 h, e quem já tem recebe 24 h (valores configuráveis no `.env`).

**Roteiro sugerido para o avaliador**

1. **H01:** no menu "Repúblicas", clique em "Cadastrar república", preencha nome, descrição, valor mensal e número de vagas (de 1 a 30) e salve. A república aparece na lista com todas as vagas disponíveis. Tente salvar com 0 vagas ou valor 0 para ver a validação.
2. **H04:** abra "Visitas", escolha um horário livre e um estudante e reserve. Tente reservar o mesmo horário de novo: o sistema recusa (horário já reservado).
3. **H07:** abra uma república com vaga disponível (por exemplo, República Kalango), reserve uma vaga para um estudante e confira a data de expiração. Tente reservar a mesma vaga para outro estudante: o sistema recusa. Use "Cancelar reserva" para liberar a vaga.
4. **Mudança (M07):** reserve uma vaga para **Mariana Costa Oliveira** (sem lugar para morar): a expiração fica em agora + 72 h. Cancele a reserva e reserve a mesma vaga para **Lucas Andrade Silva** (já tem lugar para morar): a expiração fica em agora + 24 h.

**Dados fictícios disponíveis**

- Estudantes: 8 cadastrados. Sem lugar para morar (72 h): Mariana Costa Oliveira, Gabriel Ferreira Santos, Rafael Martins Pereira, Pedro Henrique Rocha. Com lugar para morar (24 h): Lucas Andrade Silva, Beatriz Almeida Souza, Camila Rodrigues Lima, Juliana Carvalho Mendes
- Repúblicas: Kalango (2 vagas livres), Toca do Lobo (1 vaga livre), Ninho (sem vagas)
- Horários de visita: 7 horários na República Kalango, 4 livres

## Limitações conhecidas

- O telefone dos estudantes ainda aparece em `GET /api/estudantes`; o módulo contato (ADR-003, C02) não foi implementado (M05, adiada).
- H05 (deferir ou recusar visita) saiu do escopo a pedido do cliente: a confirmação é feita por telefone (M03).
- Não há login: qualquer usuário vê e altera os dados.
- A tarefa que libera reservas vencidas supõe uma única instância do back-end (ADR-004).
- Reservas feitas antes da M07 mantêm o prazo antigo (48 h): não há migração dos dados.
- Os prazos de 72 h e 24 h são hipótese do grupo e ainda precisam ser confirmados pelo cliente.

## Contato

Marcelo Henrique dos Santos — marcelo.hs@aluno.ufop.edu.br
