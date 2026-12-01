package br.com.erbs.integradorhub.service;

import br.com.erbs.integradorhub.processador.ProcessadorXml;
import br.com.erbs.integradorhub.util.ConfigLoader;
import br.com.erbs.integradorhub.util.FileUtil;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FilenameFilter;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Servico principal de integracao - versao Spring Boot (headless).
 * Responsavel por processar arquivos XML em background e integrar
 * pedidos/notas fiscais com o Sapiens.
 *
 * <p>Os 4 ciclos rodam em schedulers independentes via {@code @Scheduled},
 * cada um com seu guard contra concorrencia ({@link AtomicBoolean}),
 * permitindo que a emissao de notas comece antes de todos os pedidos
 * serem gerados. O {@code TaskScheduler} com pool de 4 threads e configurado
 * em {@link br.com.erbs.integradorhub.config.IntegradorConfig}.</p>
 */
@Service
public class IntegradorService {

    private static final Logger logger = LoggerFactory.getLogger(IntegradorService.class);

    static final long EXEC_INTERVAL_MILLIS = 10000; // 10 segundos (ciclo XML)
    static final long EXEC_INTERVAL_PEDIDOS = 60000; // 1 minuto
    static final long EXEC_INTERVAL_NOTAS = 60000; // 1 minuto
    static final long EXEC_INTERVAL_CHAVES = 60000; // 1 minuto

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
    private final IntegradorPedidoService integradorPedidoService;
    private final ProcessadorXml processadorXml;

    public IntegradorService(IntegradorPedidoService integradorPedidoService, ProcessadorXml processadorXml) {
        this.integradorPedidoService = integradorPedidoService;
        this.processadorXml = processadorXml;
        carregaParametros();
    }

    @PostConstruct
    void init() {
        logger.info("Servico de integracao iniciado - 4 ciclos independentes (XML=10s, pedidos/notas/chaves=60s)");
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
     * Ciclo de processamento de arquivos XML (Processar e Autorizar)
     */
    @Scheduled(fixedDelay = EXEC_INTERVAL_MILLIS)
    public void cicloXml() {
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
    @Scheduled(fixedDelay = EXEC_INTERVAL_PEDIDOS)
    public void cicloPedidos() {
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
    @Scheduled(fixedDelay = EXEC_INTERVAL_NOTAS)
    public void cicloNotas() {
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
    @Scheduled(fixedDelay = EXEC_INTERVAL_CHAVES)
    public void cicloChaves() {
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
                String destino = Paths.get(autorizarDir, xml.getName()).toString();
                processadorXml.processarXml(xml.getAbsolutePath(), destino);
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
                String destinoSucesso = Paths.get(autorizadoDir, xml.getName()).toString();
                String destinoFalha = Paths.get(rejeitadoDir, xml.getName()).toString();
                processadorXml.autorizarXml(
                    xml.getAbsolutePath(), 
                    destinoSucesso, 
                    destinoFalha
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
        return true;
    }

    /**
     * Obtém status do serviço para monitoring
     */
    public String getStatus() {
        return "RUNNING - 4 ciclos independentes a cada " + (EXEC_INTERVAL_MILLIS / 1000) + " segundos";
    }
}
