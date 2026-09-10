package br.com.erbs.integradorhub.service;

import br.com.erbs.integradorhub.processador.ProcessadorXml;
import br.com.erbs.integradorhub.util.ConfigLoader;
import br.com.erbs.integradorhub.utilitarios.FileUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FilenameFilter;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Serviço principal de integração - versão headless (sem UI)
 * Responsável por processar arquivos XML em background e integrar
 * pedidos/notas fiscais com o Sapiens.
 *
 * <p>Os 4 ciclos rodam em schedulers independentes, cada um com sua própria
 * thread e guard contra concorrência, permitindo que a emissão de notas
 * comece antes de todos os pedidos serem gerados.</p>
 */
public class IntegradorService {
    
    private static final Logger logger = LoggerFactory.getLogger(IntegradorService.class);
    
    private static final long EXEC_INTERVAL_SECONDS = 10; // 10 segundos
    
    private final List<ScheduledExecutorService> schedulers = new ArrayList<>();
    private boolean running = false;
    
    // guards contra execução concorrente de cada ciclo
    private final AtomicBoolean processandoXml = new AtomicBoolean(false);
    private final AtomicBoolean processandoPedidos = new AtomicBoolean(false);
    private final AtomicBoolean processandoNotas = new AtomicBoolean(false);
    private final AtomicBoolean processandoChaves = new AtomicBoolean(false);
    
    // caminhos de diretório
    private String xmlDir;
    private String processarDir;
    private String autorizarDir;
    private String autorizadoDir;
    private String rejeitadoDir;
    
    // serviço de integração de pedidos e notas com o Sapiens
    private IntegradorPedidoService integradorPedidoService;
    
    public IntegradorService() {
        carregaParametros();
        integradorPedidoService = new IntegradorPedidoService();
    }
    
    private void carregaParametros() {
        logger.info("Carregando parâmetros de configuração...");
        
        ConfigLoader.carregar();
        
        xmlDir = ConfigLoader.get("xmlDir");
        
        // Usar Paths.get() para montar caminhos de forma robusta
        processarDir = Paths.get(xmlDir, "Processar").toString();
        autorizarDir = Paths.get(xmlDir, "Autorizar").toString();
        autorizadoDir = Paths.get(xmlDir, "Autorizado").toString();
        rejeitadoDir = Paths.get(xmlDir, "Rejeitado").toString();
        
        logger.info("Diretórios configurados:");
        logger.info("  XML: {}", xmlDir);
        logger.info("  Processar: {}", processarDir);
        logger.info("  Autorizar: {}", autorizarDir);
        logger.info("  Autorizado: {}", autorizadoDir);
        logger.info("  Rejeitado: {}", rejeitadoDir);
    }
    
    /**
     * Inicia o serviço de processamento
     */
    public void start() {
        if (running) {
            logger.warn("Serviço já está em execução");
            return;
        }
        
        logger.info("Iniciando serviço de integração...");
        
        agendarCiclo("IntegradorXml", this::cicloXml);
        agendarCiclo("IntegradorPedidos", this::cicloPedidos);
        agendarCiclo("IntegradorNotas", this::cicloNotas);
        agendarCiclo("IntegradorChaves", this::cicloChaves);
        
        running = true;
        logger.info("Serviço iniciado com sucesso - 4 ciclos independentes, intervalo de {} segundos", EXEC_INTERVAL_SECONDS);
    }
    
    private void agendarCiclo(String nomeThread, Runnable ciclo) {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, nomeThread);
            t.setDaemon(false);
            return t;
        });
        scheduler.scheduleWithFixedDelay(ciclo, 0, EXEC_INTERVAL_SECONDS, TimeUnit.SECONDS);
        schedulers.add(scheduler);
    }
    
    /**
     * Para o serviço de processamento
     */
    public void stop() {
        if (!running) {
            logger.warn("Serviço não está em execução");
            return;
        }
        
        logger.info("Parando serviço de integração...");
        
        for (ScheduledExecutorService scheduler : schedulers) {
            scheduler.shutdown();
        }
        
        for (ScheduledExecutorService scheduler : schedulers) {
            try {
                if (!scheduler.awaitTermination(30, TimeUnit.SECONDS)) {
                    logger.warn("Scheduler não finalizou em 30 segundos, forçando parada");
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                logger.error("Erro ao aguardar finalização do scheduler", e);
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        
        schedulers.clear();
        running = false;
        logger.info("Serviço parado com sucesso");
    }
    
    /**
     * Ciclo de processamento de arquivos XML (Processar e Autorizar)
     */
    private void cicloXml() {
        if (!processandoXml.compareAndSet(false, true)) {
            logger.warn("Ciclo XML anterior ainda em execução, pulando");
            return;
        }
        long inicio = System.currentTimeMillis();
        try {
            processarArquivosXml();
            autorizarArquivosXml();
            long duracao = System.currentTimeMillis() - inicio;
            logger.info("Ciclo XML concluído em {} ms", duracao);
        } catch (Exception e) {
            logger.error("Erro no ciclo XML", e);
        } finally {
            processandoXml.set(false);
        }
    }
    
    /**
     * Ciclo de geração de pedidos no Sapiens
     */
    private void cicloPedidos() {
        if (!processandoPedidos.compareAndSet(false, true)) {
            logger.warn("Ciclo de pedidos anterior ainda em execução, pulando");
            return;
        }
        long inicio = System.currentTimeMillis();
        try {
            integradorPedidoService.processarPedidos();
            long duracao = System.currentTimeMillis() - inicio;
            logger.info("Ciclo de pedidos concluído em {} ms", duracao);
        } catch (Exception e) {
            logger.error("Erro no ciclo de pedidos", e);
        } finally {
            processandoPedidos.set(false);
        }
    }
    
    /**
     * Ciclo de emissão de notas fiscais no Sapiens
     */
    private void cicloNotas() {
        if (!processandoNotas.compareAndSet(false, true)) {
            logger.warn("Ciclo de notas anterior ainda em execução, pulando");
            return;
        }
        long inicio = System.currentTimeMillis();
        try {
            integradorPedidoService.processarNotas();
            long duracao = System.currentTimeMillis() - inicio;
            logger.info("Ciclo de notas concluído em {} ms", duracao);
        } catch (Exception e) {
            logger.error("Erro no ciclo de notas", e);
        } finally {
            processandoNotas.set(false);
        }
    }
    
    /**
     * Ciclo de busca de chaves de acesso
     */
    private void cicloChaves() {
        if (!processandoChaves.compareAndSet(false, true)) {
            logger.warn("Ciclo de chaves anterior ainda em execução, pulando");
            return;
        }
        long inicio = System.currentTimeMillis();
        try {
            integradorPedidoService.processarChaves();
            long duracao = System.currentTimeMillis() - inicio;
            logger.info("Ciclo de chaves concluído em {} ms", duracao);
        } catch (Exception e) {
            logger.error("Erro no ciclo de chaves", e);
        } finally {
            processandoChaves.set(false);
        }
    }
    
    /**
     * Processa arquivos XML da pasta Processar
     */
    private void processarArquivosXml() {
        File diretorio = new File(processarDir);
        
        if (!FileUtil.verificarOuCriarDiretorio(diretorio)) {
            return;
        }
        
        FilenameFilter filtroXML = (dir, nome) -> nome.toLowerCase().endsWith(".xml");
        File[] arquivosXML = diretorio.listFiles(filtroXML);
        
        if (arquivosXML == null || arquivosXML.length == 0) {
            logger.debug("Nenhum arquivo XML para processar em {}", processarDir);
            return;
        }
        
        logger.info("Encontrados {} arquivos XML para processar", arquivosXML.length);
        
        for (File xml : arquivosXML) {
            if (!xml.isFile()) {
                logger.error("Arquivo inválido: {}", xml.getName());
                continue;
            }
            
            logger.info("Processando: {}", xml.getAbsolutePath());
            
            try {
                ProcessadorXml.processarXml(xml.getAbsolutePath(), autorizarDir + xml.getName());
                logger.info("Arquivo processado com sucesso: {}", xml.getName());
            } catch (Exception e) {
                logger.error("Erro ao processar {}: {}", xml.getName(), e.getMessage(), e);
            }
        }
    }
    
    /**
     * Autoriza arquivos XML da pasta Autorizar
     */
    private void autorizarArquivosXml() {
        File diretorio = new File(autorizarDir);
        
        if (!FileUtil.verificarOuCriarDiretorio(diretorio)) {
            return;
        }
        
        FilenameFilter filtroXML = (dir, nome) -> nome.toLowerCase().endsWith(".xml");
        File[] arquivosXML = diretorio.listFiles(filtroXML);
        
        if (arquivosXML == null || arquivosXML.length == 0) {
            logger.debug("Nenhum arquivo XML para autorizar em {}", autorizarDir);
            return;
        }
        
        logger.info("Encontrados {} arquivos XML para autorizar", arquivosXML.length);
        
        for (File xml : arquivosXML) {
            if (!xml.isFile()) {
                logger.error("Arquivo inválido: {}", xml.getName());
                continue;
            }
            
            logger.info("Autorizando: {}", xml.getAbsolutePath());
            
            try {
                ProcessadorXml.autorizarXml(
                    xml.getAbsolutePath(), 
                    autorizadoDir + xml.getName(), 
                    rejeitadoDir + xml.getName()
                );
                logger.info("Arquivo autorizado com sucesso: {}", xml.getName());
            } catch (Exception e) {
                logger.error("Erro ao autorizar {}: {}", xml.getName(), e.getMessage(), e);
            }
        }
    }
    
    /**
     * Verifica se o serviço está em execução
     */
    public boolean isRunning() {
        return running;
    }
    
    /**
     * Obtém status do serviço para monitoring
     */
    public String getStatus() {
        if (running) {
            return "RUNNING - 4 ciclos independentes a cada " + EXEC_INTERVAL_SECONDS + " segundos";
        } else {
            return "STOPPED";
        }
    }
}
