package br.com.erbs.integradorhub.scheduler;

import br.com.erbs.integradorhub.service.PedidoService;
import br.com.erbs.integradorhub.service.NfceXmlService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Triggers dos 4 ciclos de integracao de NFC-e do Hub
 * (processamento/autorizacao de XML, geracao de pedidos, emissao de notas
 * e busca de chaves de acesso no Sapiens).
 *
 * <p>Contem apenas a politica de agendamento — intervalos, guards e o
 * encaminhamento para os services. Nenhuma logica de negocio aqui.</p>
 */
@Component
public class NfceScheduler {

    static final long EXEC_INTERVAL_MILLIS = 10000; // 10 segundos (ciclo XML)
    static final long EXEC_INTERVAL_PEDIDOS = 60000; // 1 minuto
    static final long EXEC_INTERVAL_NOTAS = 60000; // 1 minuto
    static final long EXEC_INTERVAL_CHAVES = 60000; // 1 minuto

    private final AtomicBoolean processandoXml = new AtomicBoolean(false);
    private final AtomicBoolean processandoPedidos = new AtomicBoolean(false);
    private final AtomicBoolean processandoNotas = new AtomicBoolean(false);
    private final AtomicBoolean processandoChaves = new AtomicBoolean(false);

    private final ExecutorCiclo executor;
    private final NfceXmlService nfceXmlService;
    private final PedidoService pedidoService;

    public NfceScheduler(ExecutorCiclo executor,
                               NfceXmlService nfceXmlService,
                               PedidoService pedidoService) {
        this.executor = executor;
        this.nfceXmlService = nfceXmlService;
        this.pedidoService = pedidoService;
    }

    /**
     * Trigger do ciclo de processamento/autorizacao de arquivos XML.
     */
    @Scheduled(fixedDelay = EXEC_INTERVAL_MILLIS)
    public void cicloXml() {
        executor.executar("XML", processandoXml, nfceXmlService::processarXmls);
    }

    /**
     * Trigger do ciclo de geracao de pedidos no Sapiens.
     */
    @Scheduled(fixedDelay = EXEC_INTERVAL_PEDIDOS)
    public void cicloPedidos() {
        executor.executar("de pedidos", processandoPedidos, pedidoService::processarPedidos);
    }

    /**
     * Trigger do ciclo de emissao de notas fiscais no Sapiens.
     */
    @Scheduled(fixedDelay = EXEC_INTERVAL_NOTAS)
    public void cicloNotas() {
        executor.executar("de notas", processandoNotas, pedidoService::processarNotas);
    }

    /**
     * Trigger do ciclo de busca de chaves de acesso.
     */
    @Scheduled(fixedDelay = EXEC_INTERVAL_CHAVES)
    public void cicloChaves() {
        executor.executar("de chaves", processandoChaves, pedidoService::processarChaves);
    }
}
