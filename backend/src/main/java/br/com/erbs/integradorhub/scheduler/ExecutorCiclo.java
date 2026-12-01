package br.com.erbs.integradorhub.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Executor compartilhado dos ciclos agendados.
 *
 * <p>Centraliza a mecanica comum de todo trigger: guard contra execucao
 * concorrente, medicao de duracao e tratamento de excecao (o erro de um
 * ciclo nunca derruba o scheduler). A logica de negocio fica nos services;
 * os schedulers apenas ligam trigger -&gt; executor -&gt; service.</p>
 */
@Component
public class ExecutorCiclo {

    private static final Logger logger = LoggerFactory.getLogger(ExecutorCiclo.class);

    /**
     * Executa um ciclo com guard de concorrencia e medicao de duracao.
     *
     * @param nome  nome do ciclo para os logs (ex: "XML", "de pedidos")
     * @param guard guard exclusivo do ciclo — cada trigger mantem o seu
     * @param ciclo logica a executar
     */
    public void executar(String nome, AtomicBoolean guard, Runnable ciclo) {
        if (!guard.compareAndSet(false, true)) {
            logger.warn("Ciclo {} anterior ainda em execução, pulando", nome);
            return;
        }
        long inicio = System.currentTimeMillis();
        try {
            ciclo.run();
            long duracao = System.currentTimeMillis() - inicio;
            logger.info("Ciclo {} concluído em {} ms", nome, duracao);
        } catch (Exception e) {
            logger.error("Erro no ciclo {}: {}", nome, e.getMessage(), e);
        } finally {
            guard.set(false);
        }
    }
}
