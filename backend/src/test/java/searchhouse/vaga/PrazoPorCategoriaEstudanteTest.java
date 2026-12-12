package searchhouse.vaga;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import searchhouse.estudante.Estudante;

/** M07 — o prazo da reserva (RN05) depende da categoria do estudante (temLugarMorar). */
class PrazoPorCategoriaEstudanteTest {

    private static final LocalDateTime RESERVADA_EM = LocalDateTime.of(2026, 12, 1, 10, 0);
    private final PrazoPorCategoriaEstudante politica = new PrazoPorCategoriaEstudante(72, 24);

    @Test
    void estudanteSemLugarParaMorarTem72Horas() {
        Estudante semLugar = new Estudante("Gabriel Ferreira Santos", "(31) 99789-0123", false);

        assertEquals(RESERVADA_EM.plusHours(72), politica.expiraEm(RESERVADA_EM, semLugar));
    }

    @Test
    void estudanteComLugarParaMorarTem24Horas() {
        Estudante comLugar = new Estudante("Lucas Andrade Silva", "(31) 99123-4567", true);

        assertEquals(RESERVADA_EM.plusHours(24), politica.expiraEm(RESERVADA_EM, comLugar));
    }

    @Test
    void estudanteNuloERecusado() {
        assertThrows(IllegalArgumentException.class, () -> politica.expiraEm(RESERVADA_EM, null));
    }
}
