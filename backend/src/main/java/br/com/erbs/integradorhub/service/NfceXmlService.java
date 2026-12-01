package br.com.erbs.integradorhub.service;

import br.com.erbs.integradorhub.processador.ProcessadorXml;
import br.com.erbs.integradorhub.util.ConfigLoader;
import br.com.erbs.integradorhub.util.FileUtil;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FilenameFilter;
import java.nio.file.Paths;

/**
 * Servico de integracao de arquivos XML de NFC-e — processa (Processar) e
 * autoriza (Autorizar) os documentos em background.
 *
 * <p>Esta classe contem apenas logica de negocio. O agendamento (trigger)
 * do ciclo XML esta em {@link br.com.erbs.integradorhub.scheduler.NfceScheduler},
 * que o dispara a cada 10 segundos via {@code ExecutorCiclo}.</p>
 */
@Service
public class NfceXmlService {

    private static final Logger logger = LoggerFactory.getLogger(NfceXmlService.class);

    // caminhos de diretório
    private String xmlDir;
    private String processarDir;
    private String autorizarDir;
    private String autorizadoDir;
    private String rejeitadoDir;

    private final ProcessadorXml processadorXml;

    public NfceXmlService(ProcessadorXml processadorXml) {
        this.processadorXml = processadorXml;
        carregaParametros();
    }

    @PostConstruct
    void init() {
        logger.info("Servico de integracao de XML iniciado");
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
     * Executa o ciclo XML completo: processa os arquivos da pasta Processar
     * e autoriza os da pasta Autorizar. Disparado pelo NfceScheduler.
     */
    public void processarXmls() {
        processarArquivosXml();
        autorizarArquivosXml();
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
        return "RUNNING";
    }
}
