package searchhouse.vaga;

import java.time.LocalDateTime;
import searchhouse.estudante.Estudante;

/**
 * Padrão Strategy (planejado na Etapa 2 para a RN05 e o cenário C01).
 * Esconde como o prazo de expiração da reserva é calculado: trocar a regra
 * (outro prazo, prazo por categoria do estudante, prazo em dias úteis...) é criar
 * outra implementação, sem mexer no resto do módulo vaga.
 *
 * M07: o contrato passou a receber o estudante que reserva, porque a regra pode
 * depender de quem reserva, e não só de quando.
 */
public interface PoliticaExpiracaoReserva {

    LocalDateTime expiraEm(LocalDateTime reservadaEm, Estudante estudante);
}
