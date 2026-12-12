package searchhouse.vaga;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class VagaConfig {

    /**
     * Relógio injetado: em teste, troca-se por um relógio fixo (dublê) em vez do horário real.
     * Usa o fuso de João Monlevade, e não o do container (que no Docker é UTC), para o
     * prazo da reserva sair no mesmo horário que o usuário vê na tela.
     */
    @Bean
    public Clock relogio(@Value("${searchhouse.fuso:America/Sao_Paulo}") String fuso) {
        return Clock.system(ZoneId.of(fuso));
    }

    /**
     * Prazo da reserva (RN05) por categoria do estudante (M07). Muda por configuração:
     * SEARCHHOUSE_RESERVA_PRAZO_HORAS_SEM_LUGAR (padrão: 72 horas) e
     * SEARCHHOUSE_RESERVA_PRAZO_HORAS_COM_LUGAR (padrão: 24 horas).
     */
    @Bean
    public PoliticaExpiracaoReserva politicaExpiracaoReserva(
            @Value("${searchhouse.reserva.prazo-horas-sem-lugar:72}") long horasSemLugar,
            @Value("${searchhouse.reserva.prazo-horas-com-lugar:24}") long horasComLugar) {
        return new PrazoPorCategoriaEstudante(horasSemLugar, horasComLugar);
    }
}
