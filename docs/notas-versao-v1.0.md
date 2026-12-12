## SearchHouse v1.0

Protótipo acadêmico (CSI410 — Engenharia de Software II, UFOP/ICEA, 2026/2). Todos os dados são fictícios.

### Como executar

`cp .env.example .env && docker compose up --build`, e depois abra http://localhost:3000. Instruções completas no [LEIAME](../LEIAME.md).

### Histórias entregues

- H01: cadastrar república e vagas
- H04: reservar horário de visita
- H07: reservar vaga com prazo de expiração
- [histórias do incremento 2]

### Mudança implementada

- [Mxx — descrição], PRs [#..]. Análise prevista × realizada em `docs/impacto-previsto.md`.

### Problemas conhecidos

- [copiar de "Limitações conhecidas" do LEIAME]

### Artefatos

- `searchhouse-backend-v1.0.jar`: API (Java 21): `java -jar searchhouse-backend-v1.0.jar`, que precisa de um PostgreSQL
- `searchhouse-frontend-v1.0.zip`: interface já compilada (arquivos estáticos)
- `searchhouse-v1.0-docker.zip`: tudo para `docker compose up --build`
- `cobertura-v1.0.zip`: relatório de cobertura do JaCoCo desta versão
