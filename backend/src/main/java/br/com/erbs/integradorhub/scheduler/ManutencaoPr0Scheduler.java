package br.com.erbs.integradorhub.scheduler;

import br.com.erbs.integradorhub.service.ManutencaoPr0Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Trigger do ciclo de escalonamento de manutencoes PR0 em grupos WhatsApp.
 *
 * <p>Contem apenas a politica de agendamento — intervalo configuravel
 * via {@code zapManutencaoIntervaloMinutos} e guard de concorrencia.
 * A logica esta em {@link ManutencaoPr0Service}.</p>
 */
@Component
public class ManutencaoPr0Scheduler {

    private final AtomicBoolean processando = new AtomicBoolean(false);

    private final ExecutorCiclo executor;
    private final ManutencaoPr0Service manutencaoService;

    public ManutencaoPr0Scheduler(ExecutorCiclo executor, ManutencaoPr0Service manutencaoService) {
        this.executor = executor;
        this.manutencaoService = manutencaoService;
    }

    @Scheduled(fixedDelayString = "#{T(br.com.erbs.integradorhub.util.ConfigLoader).getLong('zapManutencaoIntervaloMinutos') * 60000}")
    public void cicloManutencao() {
        executor.executar("de manutenção PR0", processando, manutencaoService::processarPr0);
    }
}
