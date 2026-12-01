package br.com.erbs.integradorhub.service;

import br.com.erbs.integradorhub.bean.ManutencaoPr0;
import br.com.erbs.integradorhub.dao.ManutencaoPr0DAO;
import br.com.erbs.integradorhub.util.ConfigLoader;
import br.com.erbs.integradorhub.webservice.ConnectZapClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Ciclo de escalonamento de manutencoes PR0 em grupos WhatsApp.
 *
 * <p>Porta a logica de {@code FrmIntegrarZap.chamarMetodoWsEnviarMsgZapGrupoPr0}
 * do sistema ErbsNfce para o modo headless, como agendamento independente.</p>
 *
 * <p>A cada ciclo o contador {@code e103emt.usu_stausu} e incrementado (mesmo
 * se o envio falhar — a escalada e por tempo, como no original) e a mensagem
 * vai para o grupo do nivel: 1-3 N1, 4-6 Gestao, 7-9 Direcao. Ao atingir 10
 * a manutencao sai da escalada. Quando alguem assume a OS no ERP
 * ({@code usu_stareg} vira ANDAMENTO/FINALIZADO), ela deixa de aparecer na query.</p>
 *
 * <p>Se {@code connectzapSession} estiver vazia no ambiente ativo, o ciclo
 * e ignorado antes de qualquer consulta ou gravacao (ambiente sem envio).</p>
 */
@Service
public class IntegradorManutencaoService {

    private static final Logger logger = LoggerFactory.getLogger(IntegradorManutencaoService.class);

    private static final int LIMITE_ESCALONAMENTO = 10;

    private final AtomicBoolean processando = new AtomicBoolean(false);

    private final ManutencaoPr0DAO manutencaoPr0DAO;
    private final ConnectZapClient connectZapClient;

    public IntegradorManutencaoService(ManutencaoPr0DAO manutencaoPr0DAO, ConnectZapClient connectZapClient) {
        this.manutencaoPr0DAO = manutencaoPr0DAO;
        this.connectZapClient = connectZapClient;
    }

    /**
     * Ciclo agendado — intervalo configuravel via zapManutencaoIntervaloMinutos.
     */
    @Scheduled(fixedDelayString = "#{T(br.com.erbs.integradorhub.util.ConfigLoader).getLong('zapManutencaoIntervaloMinutos') * 60000}")
    public void cicloManutencao() {
        if (!processando.compareAndSet(false, true)) {
            logger.warn("Ciclo de manutenção PR0 anterior ainda em execução, pulando");
            return;
        }
        long inicio = System.currentTimeMillis();
        try {
            processarPr0();
            long duracao = System.currentTimeMillis() - inicio;
            logger.info("Ciclo de manutenção PR0 concluído em {} ms", duracao);
        } catch (Exception e) {
            logger.error("Erro no ciclo de manutenção PR0: {}", e.getMessage(), e);
        } finally {
            processando.set(false);
        }
    }

    public void processarPr0() {
        if (ConfigLoader.getOuPadrao("connectzapSession", "").isBlank()) {
            logger.warn("connectzapSession não configurada neste ambiente — ciclo de manutenção PR0 ignorado (sem envio e sem gravação no banco)");
            return;
        }

        List<ManutencaoPr0> manutencoes = manutencaoPr0DAO.getPr0Abertas();

        if (manutencoes == null || manutencoes.isEmpty()) {
            logger.debug("Nenhuma manutenção PR0 aberta para escalonar.");
            return;
        }

        int enviada = 0;
        int falha = 0;
        int encerrada = 0;
        logger.info("Encontradas {} manutenção(ões) PR0 para escalonamento.", manutencoes.size());

        for (ManutencaoPr0 m : manutencoes) {
            MDC.put("pedidoId", String.valueOf(m.getNumorp()));
            try {
                int qtdreg = proximoNivel(m.getStausu());

                if (qtdreg >= LIMITE_ESCALONAMENTO) {
                    encerrada++;
                    logger.info("Manutenção {} (equipamento {}) atingiu o topo da escalada, encerrando avisos", m.getNummnt(), m.getCodeqp());
                    continue;
                }

                manutencaoPr0DAO.atualizarCadeiaAjuda(String.valueOf(qtdreg), m.getCodemp(), m.getCodeqp(), m.getNummnt());

                Nivel nivel = Nivel.fromQuantidade(qtdreg);
                String grupo = grupoDoNivel(nivel);
                String mensagem = montarMensagem(m, qtdreg, nivel);

                connectZapClient.enviarTextoGrupo(grupo, mensagem);
                enviada++;
                logger.info("Alerta PR0 da manutenção {} enviado ao grupo {} (nível {})", m.getNummnt(), nivel.getDescricao(), qtdreg);
            } catch (Exception e) {
                falha++;
                logger.error("Erro ao escalonar manutenção {}: {}", m.getNummnt(), e.getMessage(), e);
            } finally {
                MDC.remove("pedidoId");
            }
        }

        logger.info("Ciclo de manutenção PR0: {} enviada(s), {} falha(s), {} encerrada(s) de {} manutenção(ões)", enviada, falha, encerrada, manutencoes.size());
    }

    /**
     * Calcula o proximo nivel do contador: vazio/nulo vira 1, numerico
     * incrementa, conteudo invalido reinicia em 1.
     */
    private int proximoNivel(String stausu) {
        if (stausu == null || stausu.isBlank()) {
            return 1;
        }
        try {
            return Integer.parseInt(stausu.trim()) + 1;
        } catch (NumberFormatException e) {
            logger.warn("Conteúdo inválido em usu_stausu ('{}'), reiniciando escalonamento", stausu);
            return 1;
        }
    }

    private String grupoDoNivel(Nivel nivel) {
        return switch (nivel) {
            case NIVEL_0 -> ConfigLoader.get("zapGrupoN1");
            case SEGUNDO_NIVEL -> ConfigLoader.get("zapGrupoGestao");
            case ULTIMO_NIVEL -> ConfigLoader.get("zapGrupoDirecao");
        };
    }

    private String montarMensagem(ManutencaoPr0 m, int qtdreg, Nivel nivel) {
        return "🚨 *Atenção!* PR0 gerada! 🚨\n\n"
                + "⚙️ *Equipamento:* " + m.getCodeqp() + " - " + m.getDeseqp() + "\n"
                + "🔥 *Criticidade:* " + m.getCodpri() + "\n"
                + "💬 *Problema:* " + m.getDesmnt() + "\n"
                + "🧰 *Serviço:* " + m.getCodpro() + " - " + m.getDespro() + "\n"
                + "👤 *Usuário:* " + m.getUsuger() + " - " + m.getNomusu() + "\n\n"
                + "Por favor, priorizar o atendimento dessa PR0 imediatamente. ⚡\n\n"
                + " " + qtdreg + " - " + nivel.getDescricao();
    }

    public enum Nivel {
        NIVEL_0("Manutenção N1"),
        SEGUNDO_NIVEL("Manutenção Gestão"),
        ULTIMO_NIVEL("Manutenção Direção");

        private final String descricao;

        Nivel(String descricao) {
            this.descricao = descricao;
        }

        public String getDescricao() {
            return descricao;
        }

        public static Nivel fromQuantidade(int qtdreg) {
            if (qtdreg <= 3) {
                return NIVEL_0;
            } else if (qtdreg <= 6) {
                return SEGUNDO_NIVEL;
            } else {
                return ULTIMO_NIVEL;
            }
        }
    }
}
