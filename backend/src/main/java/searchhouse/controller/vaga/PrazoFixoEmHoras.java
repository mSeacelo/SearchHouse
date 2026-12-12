package searchhouse.vaga;

import java.time.LocalDateTime;
import searchhouse.estudante.Estudante;

/** Estratégia atual: a reserva vale um número fixo de horas a partir do momento em que foi feita. */
public class PrazoFixoEmHoras implements PoliticaExpiracaoReserva {

    private final long horas;

    public PrazoFixoEmHoras(long horas) {
        if (horas <= 0) {
            throw new IllegalArgumentException("O prazo da reserva deve ser maior que zero");
        }
        this.horas = horas;
    }

    public long getHoras() { return horas; }

    /** O prazo é o mesmo para qualquer estudante. */
    @Override
    public LocalDateTime expiraEm(LocalDateTime reservadaEm, Estudante estudante) {
        return reservadaEm.plusHours(horas);
    }
}
