package br.com.erbs.integradorhub.service;

import br.com.erbs.integradorhub.bean.NotaComprova;
import br.com.erbs.integradorhub.webservice.ZapStatus;
import br.com.erbs.integradorhub.dao.NotaComprovaDAO;
import br.com.erbs.integradorhub.util.ConfigLoader;
import br.com.erbs.integradorhub.webservice.ConnectZapClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Ciclo de comprova: envio de mensagem WhatsApp ao cliente pedindo a
 * confirmacao de entrega das baterias, com link do portal.
 *
 * <p>Porta a logica de {@code FrmIntegrarZap.chamarMetodoWsEnviarMsgZap} do
 * sistema ErbsNfce para o modo headless, como agendamento independente.</p>
 *
 * <p>Controle de envio em {@code e140nfv.usu_frepes}: 0 = pendente,
 * 1 = enviado com sucesso, -1..-(N-1) = tentativas com falha (retenta no
 * proximo ciclo), -N = desistiu. Erro funcional da API (ex: numero invalido)
 * esgota as tentativas imediatamente, pois retentar nao adianta.</p>
 *
 * <p>O ciclo so executa se {@code zapComprovaAtivo=true} no ambiente ativo
 * (ausente ou outro valor = desabilitado). Se {@code connectzapSession}
 * estiver vazia, o ciclo tambem e ignorado — sempre antes de qualquer
 * consulta ou gravacao.</p>
 */
@Service
public class IntegradorComprovaService {

    private static final Logger logger = LoggerFactory.getLogger(IntegradorComprovaService.class);

    private final AtomicBoolean processando = new AtomicBoolean(false);

    private final NotaComprovaDAO notaComprovaDAO;
    private final ConnectZapClient connectZapClient;

    public IntegradorComprovaService(NotaComprovaDAO notaComprovaDAO, ConnectZapClient connectZapClient) {
        this.notaComprovaDAO = notaComprovaDAO;
        this.connectZapClient = connectZapClient;
    }

    private enum Resultado {
        SUCESSO, FALHA, ESGOTADA
    }

    /**
     * Ciclo agendado — intervalo configuravel via zapComprovaIntervaloMinutos.
     */
    @Scheduled(fixedDelayString = "#{T(br.com.erbs.integradorhub.util.ConfigLoader).getLong('zapComprovaIntervaloMinutos') * 60000}")
    public void cicloComprova() {
        if (!processando.compareAndSet(false, true)) {
            logger.warn("Ciclo de comprova anterior ainda em execução, pulando");
            return;
        }
        long inicio = System.currentTimeMillis();
        try {
            processarComprovas();
            long duracao = System.currentTimeMillis() - inicio;
            logger.info("Ciclo de comprova concluído em {} ms", duracao);
        } catch (Exception e) {
            logger.error("Erro no ciclo de comprova: {}", e.getMessage(), e);
        } finally {
            processando.set(false);
        }
    }

    public void processarComprovas() {
        if (!"true".equalsIgnoreCase(ConfigLoader.getOuPadrao("zapComprovaAtivo", "false").trim())) {
            logger.info("Envio de comprova desabilitado neste ambiente (zapComprovaAtivo) — ciclo ignorado");
            return;
        }

        if (ConfigLoader.getOuPadrao("connectzapSession", "").isBlank()) {
            logger.warn("connectzapSession não configurada neste ambiente — ciclo de comprova ignorado (sem envio e sem gravação no banco)");
            return;
        }

        int maxTentativas = ConfigLoader.getInt("zapComprovaMaxTentativas");

        List<NotaComprova> notas = notaComprovaDAO.getNotasPendentes(maxTentativas);

        if (notas == null || notas.isEmpty()) {
            logger.debug("Nenhuma nota pendente de comprova.");
            return;
        }

        int sucesso = 0;
        int falha = 0;
        int esgotada = 0;
        logger.info("Encontradas {} nota(s) para envio de comprova.", notas.size());

        for (NotaComprova nota : notas) {
            MDC.put("pedidoId", String.valueOf(nota.getNota()));
            try {
                Resultado resultado = processarNota(nota, maxTentativas);
                switch (resultado) {
                    case SUCESSO -> sucesso++;
                    case ESGOTADA -> esgotada++;
                    default -> falha++;
                }
            } catch (Exception e) {
                falha++;
                logger.error("Erro ao processar comprova da nota {}: {}", nota.getNota(), e.getMessage(), e);
            } finally {
                MDC.remove("pedidoId");
            }
        }

        logger.info("Ciclo de comprova: {} enviada(s), {} falha(s), {} esgotada(s) de {} nota(s)", sucesso, falha, esgotada, notas.size());
    }

    private Resultado processarNota(NotaComprova nota, int maxTentativas) {
        String telefone = normalizarTelefone(nota.getTelefone());
        String link = ConfigLoader.get("portalComprovaUrl") + nota.getChave();
        String mensagem = montarMensagem(nota, link);

        ZapStatus status;
        try {
            status = connectZapClient.enviarTexto(telefone, mensagem);
        } catch (Exception e) {
            logger.warn("Falha técnica ao enviar comprova da nota {} para {}: {}", nota.getNota(), telefone, e.getMessage());
            registrarTentativaComFalha(nota);
            return Resultado.FALHA;
        }

        boolean erroFuncional = status.isErro();
        boolean erroNaMensagem = status.getMessage() != null && status.getMessage().startsWith("Error:");

        if (!erroFuncional && !erroNaMensagem) {
            registrarSucesso(nota, status, telefone);
            enviarCopiaBackup(mensagem);
            return Resultado.SUCESSO;
        }

        if (erroFuncional) {
            logger.warn("Erro funcional ao enviar comprova da nota {} para {} ({}): sem retentativa",
                    nota.getNota(), telefone, status.getMessage());
            esgotarTentativas(nota, maxTentativas);
            return Resultado.ESGOTADA;
        }

        logger.warn("Envio da comprova da nota {} retornou erro ({}), será retentado",
                nota.getNota(), status.getMessage());
        registrarTentativaComFalha(nota);
        return Resultado.FALHA;
    }

    private String montarMensagem(NotaComprova nota, String link) {
        return " Olá " + nota.getNomeCliente() + ",\n\n"
                + " Gostaríamos de confirmar se as baterias da nota fiscal [" + nota.getNota() + "] chegaram certinho?\n"
                + " Para deixar tudo mais rápido, você pode realizar a confirmação facilmente pelo link abaixo:\n\n"
                + link + "\n\n"
                + " Seu retorno ajuda a gente a garantir que tudo chegue direitinho.\n"
                + " 👉 Salve nosso número como “Baterias Erbs”.\n\n"
                + " Conte sempre conosco!";
    }

    private void registrarSucesso(NotaComprova nota, ZapStatus status, String telefone) {
        String dataHora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        String mensagemId = (status.getMsgID() != null ? status.getMsgID() : "SEM_ID")
                + " as " + dataHora + " para " + telefone;

        notaComprovaDAO.atualizarFrepes(1, nota.getEmpresa(), nota.getFilial(), nota.getNota(), nota.getCliente());
        notaComprovaDAO.registrarEnvioPedido(mensagemId, nota.getEmpresa(), nota.getNota(), nota.getCliente());

        logger.info("Comprova da nota {} enviada para {} ({})", nota.getNota(), telefone, status.getMessage());
    }

    private void registrarTentativaComFalha(NotaComprova nota) {
        int tentativas = nota.getTentativas() - 1;
        notaComprovaDAO.atualizarFrepes(tentativas, nota.getEmpresa(), nota.getFilial(), nota.getNota(), nota.getCliente());
        logger.info("Nota {} marcada com {} tentativa(s) com falha", nota.getNota(), -tentativas);
    }

    private void esgotarTentativas(NotaComprova nota, int maxTentativas) {
        notaComprovaDAO.atualizarFrepes(-maxTentativas, nota.getEmpresa(), nota.getFilial(), nota.getNota(), nota.getCliente());
    }

    private void enviarCopiaBackup(String mensagem) {
        String backupPhone = ConfigLoader.getOuPadrao("zapBackupPhone", "").trim();
        if (backupPhone.isEmpty()) {
            return;
        }
        try {
            Thread.sleep(200);
            connectZapClient.enviarTexto(backupPhone, mensagem);
            Thread.sleep(200);
        } catch (Exception e) {
            logger.warn("Erro no envio da cópia backup: {}", e.getMessage());
        }
    }

    /**
     * Mantem apenas digitos e garante o prefixo 55 (Brasil).
     * Portado de FrmIntegrarZap.normalizarTelefone.
     */
    private String normalizarTelefone(String fone) {
        if (fone == null) {
            return null;
        }
        String numero = fone.replaceAll("[^0-9]", "");
        if (!numero.startsWith("55")) {
            numero = "55" + numero;
        }
        return numero;
    }
}
