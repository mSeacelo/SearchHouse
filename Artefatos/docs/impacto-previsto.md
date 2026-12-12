# Previsão de impacto — mudança da Etapa 4 (Template 22)

> Previsão feita \*\*antes de qualquer código da mudança\*\*. As seções 1 a 4 não são editadas depois do commit;
> o resultado real entra na seção 5, em commit separado, depois da mudança implementada.

## 0\. Identificação

* **Pedido de mudança:** M07 (Template 19): prazo da reserva de vaga (RN05) passa a depender da categoria do estudante
* **Origem:** ( ) cliente (X) catálogo (Seção 8), sugerida pelo professor na avaliação da Etapa 3
* **Tipo de manutenção:**  ( ) correção de defeitos ( ) adaptação ao ambiente (X) adição ou modificação de funcionalidade
* **Cenário de modificabilidade relacionado:** C01 (Etapa 2): o cliente pede a mudança do prazo de expiração da reserva; a equipe altera só o módulo do ciclo da vaga. Medida: no máximo 1 módulo alterado e até 2 h de trabalho, com testes e implantação
* **Segredo que deveria conter a mudança:** módulo `vaga` (Etapa 2, seção 5): esconde os estados da vaga e o prazo de expiração da reserva; o prazo fica atrás da interface `PoliticaExpiracaoReserva` (Strategy, ADR-004)
* **Data da previsão:** 12/12/2026
* **Base de comparação:** tag `incremento-1` (commit  `git rev-parse --short incremento-1`)

## 1\. A mudança

**Regra nova (muda comportamento, não só aparência):** o prazo de expiração da reserva de vaga (RN05) passa a depender da **categoria do estudante**, usando o dado que o cadastro já tem (`temLugarMorar`):

|Categoria do estudante|Prazo da reserva|
|-|-|
|Sem lugar para morar (ex.: calouro de outra cidade, precisa de tempo para se organizar)|72 h|
|Com lugar para morar (só está trocando de república)|24 h|

Hoje a regra é única: 48 h para todos (`PrazoFixoEmHoras`). Os valores 72 h / 24 h são hipótese do grupo e **ficam em configuração**, para o Gabriel (cliente) ajustar sem mexer em código.

**Por que esta mudança testa o Strategy:** o Strategy de expiração (ADR-004) foi desenhado para trocar *o prazo*, mas hoje a interface só recebe o instante da reserva. Uma regra que depende de *quem* reserva obriga a olhar se o contrato do Strategy aguenta a mudança ou se ele precisa ser ampliado.

## 2\. Previsão do impacto

**Módulos afetados: 1 (`vaga`).** `estudante` só é lido (já era permitido: `vaga` → `estudante`). `reserva`, `erro` e o front-end não mudam.

|Arquivo|Previsão|Motivo|
|-|-|-|
|`PoliticaExpiracaoReserva`|**muda** (assinatura)|precisa receber o estudante, além do instante da reserva|
|`PrazoFixoEmHoras`|**muda** (assinatura)|implementa a interface; ignora o estudante|
|`PrazoPorCategoriaEstudante`|**novo**|a regra nova: escolhe o prazo pela categoria|
|`VagaService.reservar`|**muda** (poucas linhas)|busca o estudante (`findById` no lugar de `existsById`) e o passa à política|
|`VagaConfig`|**muda**|o bean passa a montar a política por categoria; duas propriedades de prazo no lugar de uma|
|`docker-compose.yml`, `.env.example`, `README.md`|**mudam**|variáveis de prazo e descrição da regra|
|`ADRs.md`|**muda**|novo ADR registrando a decisão|
|`Vaga`, `VagaRepository`, `ExpiracaoReservasJob`, `VagaController`, `Estudante`|**não mudam**|a expiração compara o `reservadaAte` já gravado; a entidade não sabe como o prazo foi calculado|

* **Banco:** nenhuma mudança de esquema. Reservas já gravadas mantêm o `reservadaAte` antigo (sem migração).
* **API:** contrato de `PUT /api/vagas/{id}/reservar` não muda; só o valor de `reservadaAte` na resposta passa a variar.
* **Tamanho:** cerca de 5 arquivos de código de produção e \~50 linhas alteradas ou novas.
* **Esforço:** cerca de 2 h (dentro do limite do cenário C01: no máximo 1 módulo e 2 h).
* **Risco principal:** o contrato do Strategy muda (não basta uma classe nova). Isso quebra a compilação de quem implementa ou chama a interface; revisar a contagem: hoje são só 2 pontos (`PrazoFixoEmHoras` e `VagaService`).
* **Risco secundário:** `reservar` deixa de usar só `existsById`; a ordem dos erros (404 vaga → 409 vaga indisponível → 404 estudante) precisa continuar igual.

### 3 Testes novos da mudança (TDD: escritos antes do código)

* `PrazoFixoEmHoras`: prazo positivo soma as horas; prazo 0 e negativo são recusados (limite).
* `PrazoPorCategoriaEstudante`: sem lugar → +72 h; com lugar → +24 h; estudante nulo recusado.
* `VagaService.reservar` com relógio fixo: prazo gravado correto para cada categoria; vaga com reserva vencida aceita nova reserva; vaga ou estudante inexistente → 404.

### 3.1 Testes já existentes (PR `test/modulo-vaga`, anteriores à mudança)

* `Vaga` (RN02, RN04, RN05), por partições e limites: cada estado aceita ou recusa reserva; reserva vence exatamente no `reservadaAte` e não vence 1 s antes.
* `VagaService.reservar`: vaga reservada ainda válida → 409; vaga ocupada → 409.

Cobertura gerada no pipeline (JaCoCo no `mvn verify`).

## 4\. Como a previsão será conferida

Depois da entrega, comparar este documento com o `git diff --stat` real (módulos, arquivos, linhas e tempo) e registrar as diferenças na seção "Resultado real", em commit separado, sem editar as seções acima.

```powershell
git diff --stat incremento-1..<ultimo commit da mudanca> -- backend/src/main
git diff --shortstat incremento-1..<ultimo commit da mudanca> -- backend/src/main
```

## 

