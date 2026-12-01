package br.com.erbs.integradorhub.scheduler;

import br.com.erbs.integradorhub.service.ComprovaService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Trigger do ciclo de comprova (confirmacao de entrega via WhatsApp).
 *
 * <p>Contem apenas a politica de agendamento — intervalo configuravel
 * via {@code zapComprovaIntervaloMinutos} e guard de concorrencia.
 * A logica esta em {@link ComprovaService}.</p>
 */
@Component
public class ComprovaScheduler {

    private final AtomicBoolean processando = new AtomicBoolean(false);

    private final ExecutorCiclo executor;
    private final ComprovaService comprovaService;

    public ComprovaScheduler(ExecutorCiclo executor, ComprovaService comprovaService) {
        this.executor = executor;
        this.comprovaService = comprovaService;
    }

    @Scheduled(fixedDelayString = "#{T(br.com.erbs.integradorhub.util.ConfigLoader).getLong('zapComprovaIntervaloMinutos') * 60000}")
    public void cicloComprova() {
        executor.executar("de comprova", processando, comprovaService::processarComprovas);
    }
}
