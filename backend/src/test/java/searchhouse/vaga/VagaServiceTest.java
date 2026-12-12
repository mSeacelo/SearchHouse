package searchhouse.vaga;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import searchhouse.estudante.Estudante;
import searchhouse.estudante.EstudanteRepository;

/**
 * Módulo vaga: RN02 (estados da vaga), RN04 (vaga reservada não aceita nova reserva)
 * e RN05 (expiração da reserva). Repositórios são dublês; o relógio é fixo.
 * M07: o prazo passa a depender da categoria do estudante (PrazoPorCategoriaEstudante).
 */
@ExtendWith(MockitoExtension.class)
class VagaServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final long PRAZO_HORAS = 48;
    private static final Long VAGA_ID = 1L;
    private static final Long ESTUDANTE_ID = 2L;
    private static final Long OUTRO_ESTUDANTE_ID = 3L;

    @Mock RepublicaRepository republicas;
    @Mock VagaRepository vagas;
    @Mock EstudanteRepository estudantes;

    private static final Clock RELOGIO_FIXO = Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private VagaService service;

    @BeforeEach
    void preparar() {
        service = servicoCom(new PrazoFixoEmHoras(PRAZO_HORAS));
    }

    private VagaService servicoCom(PoliticaExpiracaoReserva politica) {
        return new VagaService(republicas, vagas, estudantes, politica, RELOGIO_FIXO);
    }

    private Estudante estudante(boolean temLugarMorar) {
        return new Estudante("Mariana Costa Oliveira", "(31) 98456-7890", temLugarMorar);
    }

    /** Cria a vaga já no estado pedido (a entidade não expõe setter de estado). */
    private Vaga vagaNoEstado(EstadoVaga estado) {
        Republica republica = new Republica("República Kalango", "Casa perto do ICEA", new BigDecimal("450.00"));
        Vaga vaga = new Vaga(republica, 1);
        if (estado == EstadoVaga.RESERVADA) {
            // reserva ainda dentro do prazo: feita 1 hora antes de AGORA
            vaga.reservarPara(OUTRO_ESTUDANTE_ID, AGORA.minusHours(1), AGORA.minusHours(1).plusHours(PRAZO_HORAS));
        } else {
            ReflectionTestUtils.setField(vaga, "estado", estado);
        }
        return vaga;
    }

    // ---------- RN02 / RN04: reservar a vaga em cada estado ----------

    @ParameterizedTest(name = "vaga {0} aceita reserva")
    @EnumSource(value = EstadoVaga.class, names = {"DISPONIVEL", "EM_VISITA"})
    void vagaDisponivelOuEmVisitaAceitaReserva(EstadoVaga estado) {
        Vaga vaga = vagaNoEstado(estado);
        when(vagas.buscarParaAtualizar(VAGA_ID)).thenReturn(Optional.of(vaga));
        when(estudantes.findById(ESTUDANTE_ID)).thenReturn(Optional.of(estudante(false)));

        Vaga resultado = service.reservar(VAGA_ID, ESTUDANTE_ID);

        assertEquals(EstadoVaga.RESERVADA, resultado.getEstado());
        assertEquals(ESTUDANTE_ID, resultado.getEstudanteId());
        assertEquals(AGORA, resultado.getReservadaEm());
        assertEquals(AGORA.plusHours(PRAZO_HORAS), resultado.getReservadaAte());
    }

    @Test
    void vagaReservadaDentroDoPrazoRecusaNovaReserva() {
        Vaga vaga = vagaNoEstado(EstadoVaga.RESERVADA);
        when(vagas.buscarParaAtualizar(VAGA_ID)).thenReturn(Optional.of(vaga));

        ResponseStatusException ex =
                assertThrows(ResponseStatusException.class, () -> service.reservar(VAGA_ID, ESTUDANTE_ID));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("Esta vaga já está reservada", ex.getReason());
        assertEquals(OUTRO_ESTUDANTE_ID, vaga.getEstudanteId()); // quem reservou continua com a vaga
    }

    @Test
    void vagaOcupadaRecusaReserva() {
        Vaga vaga = vagaNoEstado(EstadoVaga.OCUPADA);
        when(vagas.buscarParaAtualizar(VAGA_ID)).thenReturn(Optional.of(vaga));

        ResponseStatusException ex =
                assertThrows(ResponseStatusException.class, () -> service.reservar(VAGA_ID, ESTUDANTE_ID));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("Esta vaga já está ocupada", ex.getReason());
        assertEquals(EstadoVaga.OCUPADA, vaga.getEstado());
    }

    // ---------- liberar: só a vaga reservada pode ser liberada ----------

    @Test
    void vagaReservadaELiberada() {
        Vaga vaga = vagaNoEstado(EstadoVaga.RESERVADA);
        when(vagas.buscarParaAtualizar(VAGA_ID)).thenReturn(Optional.of(vaga));

        Vaga resultado = service.liberar(VAGA_ID);

        assertEquals(EstadoVaga.DISPONIVEL, resultado.getEstado());
        assertNull(resultado.getEstudanteId());
        assertNull(resultado.getReservadaEm());
        assertNull(resultado.getReservadaAte());
    }

    @ParameterizedTest(name = "vaga {0} não pode ser liberada")
    @EnumSource(value = EstadoVaga.class, names = {"DISPONIVEL", "EM_VISITA", "OCUPADA"})
    void vagaSemReservaNaoPodeSerLiberada(EstadoVaga estado) {
        Vaga vaga = vagaNoEstado(estado);
        when(vagas.buscarParaAtualizar(VAGA_ID)).thenReturn(Optional.of(vaga));

        ResponseStatusException ex =
                assertThrows(ResponseStatusException.class, () -> service.liberar(VAGA_ID));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("Esta vaga não está reservada", ex.getReason());
        assertEquals(estado, vaga.getEstado()); // o estado não muda
    }

    // ---------- RN05: expiração no tempo certo ----------

    @Test
    void expiracaoUsaOHorarioAtualELiberaAsReservasVencidas() {
        Vaga vencida = vagaNoEstado(EstadoVaga.DISPONIVEL);
        vencida.reservarPara(ESTUDANTE_ID, AGORA.minusHours(PRAZO_HORAS), AGORA); // vence exatamente agora
        when(vagas.findByEstadoAndReservadaAteLessThanEqual(EstadoVaga.RESERVADA, AGORA))
                .thenReturn(List.of(vencida));

        int liberadas = service.expirarReservasVencidas();

        verify(vagas).findByEstadoAndReservadaAteLessThanEqual(EstadoVaga.RESERVADA, AGORA);
        assertEquals(1, liberadas);
        assertEquals(EstadoVaga.DISPONIVEL, vencida.getEstado());
        assertNull(vencida.getEstudanteId());
    }

    // ---------- M07: prazo por categoria do estudante ----------

    @ParameterizedTest(name = "estudante com lugar para morar = {0} recebe {1} h")
    @CsvSource({"false, 72", "true, 24"})
    void prazoGravadoDependeDaCategoriaDoEstudante(boolean temLugarMorar, long horasEsperadas) {
        VagaService porCategoria = servicoCom(new PrazoPorCategoriaEstudante(72, 24));
        when(vagas.buscarParaAtualizar(VAGA_ID)).thenReturn(Optional.of(vagaNoEstado(EstadoVaga.DISPONIVEL)));
        when(estudantes.findById(ESTUDANTE_ID)).thenReturn(Optional.of(estudante(temLugarMorar)));

        Vaga resultado = porCategoria.reservar(VAGA_ID, ESTUDANTE_ID);

        assertEquals(AGORA, resultado.getReservadaEm());
        assertEquals(AGORA.plusHours(horasEsperadas), resultado.getReservadaAte());
    }

    @Test
    void vagaComReservaVencidaAceitaNovaReserva() {
        Vaga vaga = vagaNoEstado(EstadoVaga.DISPONIVEL);
        vaga.reservarPara(OUTRO_ESTUDANTE_ID, AGORA.minusHours(PRAZO_HORAS), AGORA); // venceu exatamente agora
        when(vagas.buscarParaAtualizar(VAGA_ID)).thenReturn(Optional.of(vaga));
        when(estudantes.findById(ESTUDANTE_ID)).thenReturn(Optional.of(estudante(false)));

        Vaga resultado = service.reservar(VAGA_ID, ESTUDANTE_ID);

        assertEquals(EstadoVaga.RESERVADA, resultado.getEstado());
        assertEquals(ESTUDANTE_ID, resultado.getEstudanteId());
        assertEquals(AGORA.plusHours(PRAZO_HORAS), resultado.getReservadaAte());
    }

    @Test
    void vagaInexistenteRetorna404() {
        when(vagas.buscarParaAtualizar(VAGA_ID)).thenReturn(Optional.empty());

        ResponseStatusException ex =
                assertThrows(ResponseStatusException.class, () -> service.reservar(VAGA_ID, ESTUDANTE_ID));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Vaga não encontrada", ex.getReason());
    }

    @Test
    void estudanteInexistenteRetorna404ENaoReservaAVaga() {
        Vaga vaga = vagaNoEstado(EstadoVaga.DISPONIVEL);
        when(vagas.buscarParaAtualizar(VAGA_ID)).thenReturn(Optional.of(vaga));
        when(estudantes.findById(ESTUDANTE_ID)).thenReturn(Optional.empty());

        ResponseStatusException ex =
                assertThrows(ResponseStatusException.class, () -> service.reservar(VAGA_ID, ESTUDANTE_ID));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Estudante não encontrado", ex.getReason());
        assertEquals(EstadoVaga.DISPONIVEL, vaga.getEstado());
    }
}
