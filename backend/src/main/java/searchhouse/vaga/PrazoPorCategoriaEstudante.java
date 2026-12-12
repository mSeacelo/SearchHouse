package searchhouse.vaga;

import java.time.LocalDateTime;
import searchhouse.estudante.Estudante;

/**
 * M07: o prazo da reserva (RN05) depende da categoria do estudante.
 * Quem ainda não tem lugar para morar recebe um prazo maior para se organizar;
 * quem já tem (só está trocando de república) recebe um prazo menor.
 * Os dois prazos vêm da configuração (VagaConfig), para o cliente ajustar sem mudar código.
 */
public class PrazoPorCategoriaEstudante implements PoliticaExpiracaoReserva {

    private final long horasSemLugar;
    private final long horasComLugar;

    public PrazoPorCategoriaEstudante(long horasSemLugar, long horasComLugar) {
        if (horasSemLugar <= 0 || horasComLugar <= 0) {
            throw new IllegalArgumentException("Os prazos da reserva devem ser maiores que zero");
        }
        this.horasSemLugar = horasSemLugar;
        this.horasComLugar = horasComLugar;
    }

    @Override
    public LocalDateTime expiraEm(LocalDateTime reservadaEm, Estudante estudante) {
        if (estudante == null) {
            throw new IllegalArgumentException("O estudante da reserva é obrigatório");
        }
        long horas = estudante.isTemLugarMorar() ? horasComLugar : horasSemLugar;
        return reservadaEm.plusHours(horas);
    }
}
