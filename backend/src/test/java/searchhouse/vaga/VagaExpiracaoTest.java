package searchhouse.vaga;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import searchhouse.estudante.Estudante;

/**
 * RN05 — expiração da reserva de vaga.
 * Casos definidos no ADR-004 ("Como verificar"): a reserva expira exatamente no limite
 * do prazo e ainda vale logo antes dele. Horários fixos, sem relógio real.
 */
class VagaExpiracaoTest {

    private static final LocalDateTime RESERVADA_EM = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final PoliticaExpiracaoReserva PRAZO_48H = new PrazoFixoEmHoras(48);

    private Vaga vagaReservada() {
        Republica republica = new Republica("República Kalango", "Casa perto do ICEA", new BigDecimal("450.00"));
        Vaga vaga = new Vaga(republica, 1);
        Estudante estudante = new Estudante("Mariana Costa Oliveira", "(31) 98456-7890", false);
        vaga.reservarPara(2L, RESERVADA_EM, PRAZO_48H.expiraEm(RESERVADA_EM, estudante));
        return vaga;
    }

    @Test
    void reservaExpiraExatamenteNoLimiteDoPrazo() {
        // Preparar
        Vaga vaga = vagaReservada();
        LocalDateTime noLimite = RESERVADA_EM.plusHours(48);

        // Executar e verificar
        assertTrue(vaga.reservaVencidaEm(noLimite));
        assertTrue(vaga.aceitaReservaEm(noLimite));
    }

    @Test
    void reservaAindaValeLogoAntesDoLimite() {
        // Preparar
        Vaga vaga = vagaReservada();
        LocalDateTime umSegundoAntes = RESERVADA_EM.plusHours(48).minusSeconds(1);

        // Executar e verificar
        assertFalse(vaga.reservaVencidaEm(umSegundoAntes));
        assertFalse(vaga.aceitaReservaEm(umSegundoAntes));
    }
}
