package searchhouse.vaga;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import searchhouse.estudante.Estudante;

/** M07 — a estratégia antiga continua valendo com o novo contrato: ignora o estudante. */
class PrazoFixoEmHorasTest {

    private static final LocalDateTime RESERVADA_EM = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Test
    void prazoPositivoSomaAsHorasAoInstanteDaReserva() {
        PrazoFixoEmHoras politica = new PrazoFixoEmHoras(48);
        Estudante qualquer = new Estudante("Mariana Costa Oliveira", "(31) 98456-7890", false);

        assertEquals(RESERVADA_EM.plusHours(48), politica.expiraEm(RESERVADA_EM, qualquer));
    }

    @ParameterizedTest(name = "prazo de {0} h é recusado")
    @ValueSource(longs = {0, -1})
    void prazoZeroOuNegativoERecusado(long horas) {
        assertThrows(IllegalArgumentException.class, () -> new PrazoFixoEmHoras(horas));
    }
}
