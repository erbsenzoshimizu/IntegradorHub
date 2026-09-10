package br.com.erbs.integradorhub;

import br.com.erbs.integradorhub.conexao.JdbiFactory;
import br.com.erbs.integradorhub.service.IntegradorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CountDownLatch;

/**
 * Classe principal para execução como serviço (headless)
 * Substitui a UI Swing para operação em background
 */
public class IntegradorApplication {
    
    private static final Logger logger = LoggerFactory.getLogger(IntegradorApplication.class);
    
    private static IntegradorService integradorService;
    private static final CountDownLatch shutdownLatch = new CountDownLatch(1);
    
    public static void main(String[] args) {
        logger.info("========================================");
        logger.info("Integrador Hub - Serviço Headless");
        logger.info("Java: {}", System.getProperty("java.version"));
        logger.info("========================================");
        
        // Adicionar hook para shutdown gracioso
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("Recebido sinal de shutdown...");
            stopService();
        }));
        
        try {
            startService();
            
            // Manter a aplicação rodando até receber sinal de parada
            logger.info("Serviço em execução. Pressione Ctrl+C para parar.");
            shutdownLatch.await();
            
        } catch (InterruptedException e) {
            logger.info("Serviço interrompido");
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            logger.error("Erro fatal na aplicação", e);
            System.exit(1);
        }
        
        logger.info("Aplicação finalizada");
    }
    
    /**
     * Inicia o serviço de integração
     */
    private static void startService() {
        try {
            logger.info("Iniciando serviço de integração...");
            
            integradorService = new IntegradorService();
            integradorService.start();
            
            logger.info("Serviço iniciado com sucesso");
            logger.info("Status: {}", integradorService.getStatus());
            
        } catch (Exception e) {
            logger.error("Erro ao iniciar serviço", e);
            throw new RuntimeException("Falha na inicialização do serviço", e);
        }
    }
    
    /**
     * Para o serviço de integração
     */
    private static void stopService() {
        if (integradorService != null) {
            try {
                logger.info("Parando serviço de integração...");
                integradorService.stop();
                logger.info("Serviço parado com sucesso");
            } catch (Exception e) {
                logger.error("Erro ao parar serviço", e);
            }
        }

        // Fecha o pool de conexões HikariCP
        JdbiFactory.close();

        // Libera o latch para finalizar a aplicação
        shutdownLatch.countDown();
    }
}
