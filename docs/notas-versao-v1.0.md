## SearchHouse v1.0

Protótipo acadêmico (CSI410 — Engenharia de Software II, UFOP/ICEA, 2026/2). Todos os dados são fictícios.

### Como executar

`cp .env.example .env && docker compose up --build`, e depois abra http://localhost:3000. Instruções completas no [README (LEIAME do Template 24)](https://github.com/mSeacelo/SearchHouse/blob/v1.0/README.md).

### Histórias entregues

- H01: cadastrar república e vagas
- H04: reservar horário de visita
- H07: reservar vaga com prazo de expiração

### Mudança implementada

- **M07: prazo da reserva por categoria do estudante.** Quem não tem lugar para morar recebe 72 h, e quem já tem recebe 24 h. Os valores ficam no `.env` (`RESERVA_PRAZO_HORAS_SEM_LUGAR` e `RESERVA_PRAZO_HORAS_COM_LUGAR`). Implementada com o novo Strategy `PrazoPorCategoriaEstudante`. Previsão de impacto em `docs/impacto-previsto.md`, feita antes do código.

### Problemas conhecidos

- O telefone dos estudantes ainda aparece em `GET /api/estudantes` (módulo contato e C02 não implementados).
- H05 (deferir ou recusar visita) fora do escopo, a pedido do cliente.
- Sem login: qualquer usuário vê e altera os dados.
- A expiração automática supõe uma única instância do back-end.
- Reservas feitas antes da M07 mantêm o prazo antigo (48 h).
- Os prazos de 72 h e 24 h ainda não foram confirmados pelo cliente.

### Artefatos

- `searchhouse-backend-v1.0.jar`: API (Java 21): `java -jar searchhouse-backend-v1.0.jar`, que precisa de um PostgreSQL
- `searchhouse-frontend-v1.0.zip`: interface já compilada (arquivos estáticos)
- `searchhouse-v1.0-docker.zip`: tudo para `docker compose up --build`
- `cobertura-v1.0.zip`: relatório de cobertura do JaCoCo desta versão
