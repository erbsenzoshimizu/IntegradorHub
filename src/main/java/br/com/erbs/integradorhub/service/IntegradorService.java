package br.com.erbs.integradorhub.service;

import br.com.erbs.integradorhub.processador.ProcessadorXml;
import br.com.erbs.integradorhub.util.ConfigLoader;
import br.com.erbs.integradorhub.utilitarios.FileUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FilenameFilter;
import java.nio.file.Paths;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Serviço principal de integração - versão headless (sem UI)
 * Responsável por processar arquivos XML em background e integrar
 * pedidos/notas fiscais com o Sapiens.
 */
public class IntegradorService {
    
    private static final Logger logger = LoggerFactory.getLogger(IntegradorService.class);
    
    private static final long EXEC_INTERVAL_SECONDS = 10; // 10 segundos
    
    private ScheduledExecutorService scheduler;
    private boolean running = false;
    
    // guard contra execução concorrente do ciclo de processamento
    private final AtomicBoolean processando = new AtomicBoolean(false);
    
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
        
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "IntegradorService");
            t.setDaemon(false);
            return t;
        });
        
        scheduler.scheduleWithFixedDelay(
            this::processarArquivos,
            0, // iniciar imediatamente
            EXEC_INTERVAL_SECONDS,
            TimeUnit.SECONDS
        );
        
        running = true;
        logger.info("Serviço iniciado com sucesso - intervalo de {} segundos", EXEC_INTERVAL_SECONDS);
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
        
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(30, TimeUnit.SECONDS)) {
                    logger.warn("Serviço não finalizou em 30 segundos, forçando parada");
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                logger.error("Erro ao aguardar finalização do serviço", e);
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        
        running = false;
        logger.info("Serviço parado com sucesso");
    }
    
    /**
     * Método principal de processamento - executado periodicamente
     */
    private void processarArquivos() {
        if (!processando.compareAndSet(false, true)) {
            logger.warn("Ciclo anterior ainda em execução, pulando este ciclo");
            return;
        }
        long inicioCiclo = System.currentTimeMillis();
        try {
            logger.info("Iniciando ciclo de processamento...");
            
            processarArquivosXml();
            autorizarArquivosXml();
            integradorPedidoService.processarPedidos();
            integradorPedidoService.processarNotas();
            integradorPedidoService.processarChaves();
            
            long duracao = System.currentTimeMillis() - inicioCiclo;
            logger.info("Ciclo de processamento concluído em {} ms", duracao);
            
        } catch (Exception e) {
            long duracao = System.currentTimeMillis() - inicioCiclo;
            logger.error("Erro no ciclo de processamento após {} ms", duracao, e);
            // Não lança exceção para não parar o scheduler
        } finally {
            processando.set(false);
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
            return "RUNNING - Processando arquivos a cada " + EXEC_INTERVAL_SECONDS + " segundos";
        } else {
            return "STOPPED";
        }
    }
}
