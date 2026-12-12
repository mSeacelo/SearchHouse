# SearchHouse — Registros de decisão de arquitetura (ADRs)

CSI410 — Engenharia de Software II — 2026/2 · Arthur Silva Santos e Marcelo Henrique dos Santos

ADR-001 a ADR-003 foram copiados do documento de arquitetura da Etapa 2, com o texto original. O ADR-001 recebe a atualização dos itens reutilizados da Etapa 3, e o ADR-004 vem do relatório da Etapa 3.

### ADR-001 — Tecnologia e reúso

| **Campo** | **Conteúdo** |
| --- | --- |
| Status | Aceito (15/11/2026) |
| Responsável | Marcelo Henrique dos Santos |
| Contexto | Precisamos escolher linguagem, framework, persistência e infraestrutura para um sistema web feito por duas pessoas em poucas semanas. Os cenários pedem regras de negócio testáveis no servidor (C01, C02) e garantia de que dois pedidos simultâneos ao mesmo horário não passem juntos (C03), o que exige transações e travamento no banco. A disciplina usa Java nas atividades práticas. |
| Alternativas consideradas | (a) Java 21 + Spring Boot (Web, Data JPA) + PostgreSQL, com front-end em React + TypeScript.(b) Node.js + Express em TypeScript nos dois lados, com PostgreSQL.(c) Back-end como serviço (Supabase/Firebase) acessado direto pelo front-end, sem servidor próprio. |
| Decisão | Opção (a). Back-end em Java 21 com Spring Boot 3.3; persistência com Spring Data JPA em PostgreSQL 16; front-end em React 18 + TypeScript com Vite, servido por nginx; Docker Compose para subir tudo; GitHub Actions para a integração contínua. |
| Consequências | Melhora: o grupo já usa Java na disciplina; o Spring dá transações declarativas e travamento pessimista pronto (@Lock), que atende C03; JUnit e MockMvc permitem testar as regras sem banco. O PostgreSQL garante integridade com chaves estrangeiras.Piora: duas linguagens no projeto (Java e TypeScript) e build mais lento do que em Node; o Spring tem curva de aprendizado.Fica difícil de mudar: trocar o framework do back-end ou sair do modelo relacional. A opção (c) foi descartada porque deixaria a regra de liberação de contato (RN03, C02) dependente de regras de acesso do serviço externo, mais difíceis de testar. |

**Itens reutilizados:**

| **Item** | **Versão** | **Licença** | **Para quê** |
| --- | --- | --- | --- |
| Java (Eclipse Temurin) | 21 | GPLv2 + Classpath Exception | Linguagem e JVM do back-end |
| Spring Boot (starter-parent, web, data-jpa, test) | 3.3.2 | Apache 2.0 | API REST, persistência e testes |
| Driver JDBC PostgreSQL | gerenciado pelo Spring Boot 3.3.2 | BSD-2-Clause | Conexão com o banco |
| Maven (imagem de build) | 3.8.8 | Apache 2.0 | Build e testes |
| PostgreSQL | 16 (alpine) | PostgreSQL License | Banco de dados |
| React e React DOM | 18.3 | MIT | Interface |
| React Router | 6.26 | MIT | Navegação entre telas |
| TypeScript | 5.5 | Apache 2.0 | Tipagem do front-end |
| Vite e @vitejs/plugin-react | 5.4 / 4.3 | MIT | Build do front-end |
| Node.js (imagem de build) | 20 (alpine) | MIT | Build do front-end |
| nginx | 1.27 (alpine) | BSD-2-Clause | Servir o front-end e repassar /api |
| Docker Compose | v2 | Apache 2.0 | Subir banco, API e front-end juntos |
| GitHub Actions (checkout, setup-java, setup-node) | v4 | MIT | Integração contínua |

**Itens reutilizados adicionados na Etapa 3 (atualização do ADR-001):**

| Item reutilizado e versão | Para que foi usado | Licença | Alternativas consideradas | Por que foi escolhido |
| --- | --- | --- | --- | --- |
| Tailwind CSS 3.4 | Estilo das telas do front-end refeito | MIT | CSS puro; biblioteca de componentes | Tela refeita com Claude já nesse estilo |
| PostCSS 8.5 e Autoprefixer 10.7 | Processar o Tailwind no build do Vite | MIT | — | Exigidos pelo Tailwind |
| Spring Scheduling (parte do Spring Boot 3.3.2) | Tarefa que libera reservas vencidas | Apache 2.0 | Fila externa; só verificar ao consultar | Sem dependência nova; ver ADR-004 |

### ADR-002 — Estilo arquitetural

| **Campo** | **Conteúdo** |
| --- | --- |
| Status | Aceito (15/11/2026) |
| Responsável | Marcelo Henrique dos Santos |
| Contexto | O sistema tem poucos usuários simultâneos (C04: 30), é mantido por duas pessoas e precisa absorver mudanças em regras específicas (C01) e esconder dados de contato até o momento certo (C02). |
| Alternativas consideradas | (a) Cliente-servidor com back-end monolítico em camadas (API → domínio → persistência), módulos por assunto.(b) Microsserviços (um serviço para agenda, outro para contato, outro para repúblicas).(c) MVC renderizado no servidor (Spring MVC + Thymeleaf), sem front-end separado. |
| Decisão | Opção (a). O front-end React é um cliente que só fala com o back-end pela API /api. O back-end é um monólito com três camadas e módulos de domínio (estudante, reserva, vaga, contato), com regras de dependência explícitas (seção 5). |
| Consequências | Melhora: implantação simples (um processo de back-end); uma transação só cobre a agenda e a vaga; as camadas deixam as regras testáveis sem web e sem banco; o front-end pode mudar de visual sem tocar nas regras.Piora: os módulos compartilham o mesmo processo e o mesmo banco, então a separação depende de disciplina na revisão de código; não escala módulos separadamente (não é necessário para C04).Descartadas: (b) traria implantação, comunicação pela rede e dados distribuídos sem nenhum cenário que exija isso; (c) misturaria apresentação e regra e deixaria a API sem uso para outros clientes. |

### ADR-003 — Cenário de maior prioridade: privacidade do contato (C02)

| **Campo** | **Conteúdo** |
| --- | --- |
| Status | Aceito (15/11/2026) |
| Responsável | Arthur Silva Santos |
| Cenário atendido | C02 — usuário sem permissão não vê o contato da outra parte (RN03). Foi o atributo apontado pelo cliente como o mais importante. |
| Contexto | O telefone é o dado mais sensível do sistema. A regra de quando ele é liberado (RN03) ainda pode mudar com o cliente. Se cada tela ou cada endpoint decidir sozinho se mostra o contato, basta um esquecimento para vazar, e a mudança da regra precisaria ser feita em vários lugares. |
| Alternativas consideradas | (a) Esconder o contato no front-end, que recebe o dado completo e decide o que exibir.(b) Verificar a permissão em cada controller que devolve dados de estudante ou república.(c) Concentrar a decisão em um módulo de domínio “contato” no back-end: só ele lê telefones, e os demais módulos devolvem respostas sem contato. |
| Decisão | Opção (c). O módulo contato é o único que consulta telefones e decide a liberação, consultando o estado da visita no módulo reserva. As respostas dos outros endpoints usam DTOs sem telefone. Tentativas negadas devolvem 403 e são registradas em log. |
| Consequências | Melhora: a regra de liberação fica em um só lugar (mudar a RN03 altera um módulo) e pode ser testada com testes de API usando usuários sem permissão, como pede a medida do C02.Piora: o front-end precisa de uma chamada a mais para obter o contato; o módulo contato depende de reserva e de estudante.Pendência registrada: no esqueleto, GET /api/estudantes ainda devolve o telefone. Isso contraria esta decisão e será corrigido no incremento 1, junto com a criação do módulo contato.Descartadas: (a) o dado chegaria ao navegador e poderia ser lido na rede; (b) espalha a regra e depende de ninguém esquecer a verificação. |

### ADR-004 — Expiração da reserva de vaga

| Campo | Conteúdo |
| --- | --- |
| Status | (X) proposto ( ) aceito ( ) substituído por ADR-____ |
| Data / Responsável | Arthur Silva Santos |
| Cenários e regras | C01, RN02, RN04, RN05 |
| Contexto | O cliente vai definir o prazo da reserva (RN05) e pode mudá-lo (C01: no máximo 1 módulo e até 2 h). A vaga precisa voltar a "disponível" sozinha quando o prazo vence. No Docker o servidor roda em UTC, o que deslocaria o prazo em 3 h em relação ao horário que o usuário vê. |
| Alternativas | (a) Prazo escrito no código da regra. Vantagem: simples. Desvantagem: mudar o prazo exige alterar e reimplantar.<br>(b) Prazo atrás da interface `PoliticaExpiracaoReserva` (Strategy), com valor lido de `RESERVA_PRAZO_HORAS` e relógio (`Clock`) injetado no fuso de São Paulo. Vantagem: o prazo muda sem tocar no código e o teste usa relógio fixo. Desvantagem: uma interface e uma classe a mais.<br>(c) Só uma tarefa agendada. Desvantagem: a consulta pode mostrar vaga vencida por até 1 minuto. |
| Decisão | Opção (b), mais a expiração em dois pontos: ao consultar (`expirarReservasVencidas()`) e por tarefa a cada minuto. O fuso é configurável por `SEARCHHOUSE_FUSO` (padrão `America/Sao_Paulo`). |

| O que melhora | O que piora (trade-off) | O que fica mais difícil de mudar depois |
| --- | --- | --- |
| Mudar o prazo é só configuração; regra de prazo nova é uma classe; teste sem esperar o relógio real. | A consulta de repúblicas faz uma escrita (libera vencidas) dentro de uma operação de leitura; mais uma tarefa em segundo plano. | Rodar mais de uma instância do back-end, porque cada uma teria sua tarefa agendada. |

**Como verificar:** teste de unidade com relógio fixo (reserva expira exatamente no limite e logo antes dele) e mudança de `RESERVA_PRAZO_HORAS` sem alterar código.

### ADR-005 — Prazo da reserva por categoria do estudante (mudança da Etapa 4)

| Campo | Conteúdo |
| --- | --- |
| Status | ( ) proposto (X) aceito ( ) substituído por ADR-____ |
| Data / Responsável | 12/12/2026 / Marcelo Henrique dos Santos |
| Cenários e regras | C01, RN04, RN05. Estende o ADR-004 (não o substitui). |
| Contexto | O prazo da reserva deixou de ser único (48 h): quem ainda não tem lugar para morar (ex.: calouro de outra cidade) precisa de mais tempo para se organizar do que quem já tem. A interface `PoliticaExpiracaoReserva` só recebia o instante da reserva, então não dava para decidir o prazo pelo estudante. Os valores (72 h / 24 h) são hipótese do grupo, a confirmar com o cliente. |
| Alternativas | (a) `if` por categoria dentro de `VagaService.reservar`. Vantagem: nenhuma classe nova. Desvantagem: a regra de prazo volta para o service e some o ganho do ADR-004.<br>(b) Manter a interface e criar uma política por categoria, escolhida no service (`if` no service que pega a política certa). Vantagem: a interface não muda. Desvantagem: a escolha da regra fica fora do Strategy.<br>(c) Ampliar a interface para receber o estudante e criar `PrazoPorCategoriaEstudante`, que escolhe entre dois prazos configurados. Vantagem: a regra inteira fica atrás do Strategy; o prazo de cada categoria é configuração. Desvantagem: o contrato da interface muda e a política passa a depender de `Estudante`. |
| Decisão | Opção (c). `expiraEm(reservadaEm, estudante)`; `PrazoPorCategoriaEstudante` usa `temLugarMorar` do estudante; prazos em `SEARCHHOUSE_RESERVA_PRAZO_HORAS_SEM_LUGAR` e `SEARCHHOUSE_RESERVA_PRAZO_HORAS_COM_LUGAR` (no `.env`: `RESERVA_PRAZO_HORAS_SEM_LUGAR` e `RESERVA_PRAZO_HORAS_COM_LUGAR`). |

| O que melhora | O que piora (trade-off) | O que fica mais difícil de mudar depois |
| --- | --- | --- |
| Nova regra de prazo continua sendo uma classe; o service só chama a política; teste de cada categoria sem relógio real. | O Strategy depende de `Estudante` (o módulo vaga já podia depender de estudante); `reservar` carrega o estudante em vez de só checar se existe. | Categoria baseada em dado que não seja do estudante (ex.: tipo de vaga) exigiria ampliar o contrato. |
