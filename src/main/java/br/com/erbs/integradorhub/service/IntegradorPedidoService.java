package br.com.erbs.integradorhub.service;

import br.com.erbs.integradorhub.bean.Hub;
import br.com.erbs.integradorhub.bean.Pedido;
import br.com.erbs.integradorhub.bean.PedidoItens;
import br.com.erbs.integradorhub.bean.PedidoSerie;
import br.com.erbs.integradorhub.dao.HubDAO;
import br.com.erbs.integradorhub.dao.NotaFiscalChaveDAO;
import br.com.erbs.integradorhub.dao.PedidoDAO;
import br.com.erbs.integradorhub.dao.PedidoErpDAO;
import br.com.erbs.integradorhub.dao.PedidoItensDAO;
import br.com.erbs.integradorhub.dao.PedidoSerieDAO;
import br.com.erbs.integradorhub.webservice.WsNotaErp;
import br.com.erbs.integradorhub.webservice.WsPedidoErp;
import br.com.erbs.integradorhub.webservice.WsSapiensBase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Serviço de integração de pedidos e notas fiscais com o Sapiens.
 * Substitui a lógica do FrmIntegrar do ErbsNfce, em modo headless.
 *
 * Ciclo 1: Pedidos TRANSMITIDO → geração de pedido no Sapiens → emissão de NFC-e
 * Ciclo 2: Pedidos FECHADO sem chave → busca da chave de acesso em e140ide
 */
public class IntegradorPedidoService {

    private static final Logger logger = LoggerFactory.getLogger(IntegradorPedidoService.class);

    private final PedidoDAO pedidoDAO;
    private final PedidoItensDAO pedidoItensDAO;
    private final PedidoSerieDAO pedidoSerieDAO;
    private final HubDAO hubDAO;
    private final PedidoErpDAO pedidoErpDAO;
    private final NotaFiscalChaveDAO notaFiscalChaveDAO;

    public IntegradorPedidoService() {
        this.pedidoDAO = new PedidoDAO();
        this.pedidoItensDAO = new PedidoItensDAO();
        this.pedidoSerieDAO = new PedidoSerieDAO();
        this.hubDAO = new HubDAO();
        this.pedidoErpDAO = new PedidoErpDAO();
        this.notaFiscalChaveDAO = new NotaFiscalChaveDAO();
    }

    /**
     * Ciclo 1: Processa pedidos transmitidos → gera pedido e nota no Sapiens.
     */
    public void processarPedidos() {
        try {
            logger.info("Iniciando ciclo de processamento de pedidos...");

            List<Pedido> pedidos = pedidoDAO.getPedidos("", 
                    " and usu_thubped.usu_tnspro = '905HB' and usu_thubped.usu_staped = 'TRANSMITIDO' order by usu_thubped.usu_codlan ");

            if (pedidos == null || pedidos.isEmpty()) {
                logger.debug("Nenhum pedido TRANSMITIDO para processar.");
                return;
            }

            int sucesso = 0;
            int falha = 0;
            logger.info("Encontrados {} pedido(s) para processar.", pedidos.size());

            for (Pedido pedido : pedidos) {
                MDC.put("pedidoId", String.valueOf(pedido.getCodigo()));
                try {
                    processarPedido(pedido);
                    sucesso++;
                } catch (Exception e) {
                    falha++;
                    logger.error("Erro ao processar pedido {}: {}", pedido.getCodigo(), e.getMessage(), e);
                    marcarErro(pedido, "Erro no processamento: " + e.getMessage());
                } finally {
                    MDC.remove("pedidoId");
                }
            }

            logger.info("Ciclo de pedidos concluído: {} sucesso(s), {} falha(s) de {} pedido(s)", sucesso, falha, pedidos.size());

        } catch (Exception e) {
            logger.error("Erro no ciclo de processamento de pedidos: {}", e.getMessage(), e);
        }
    }

    private void processarPedido(Pedido pedido) throws Exception {
        Hub hub = hubDAO.getHub("", " and usu_codlan = " + pedido.getHubcodigo());
        if (hub == null || hub.getCodigo() <= 0) {
            logger.warn("Hub não encontrado para o pedido {} (hubcodigo={})", pedido.getCodigo(), pedido.getHubcodigo());
            return;
        }

        // Marca como ENVIADO
        pedido.setStatus("ENVIADO");
        pedido.setLogerp("Pedido no ERP " + pedido.getCodigo());
        pedidoDAO.atualizarPedido(pedido);

        pedido.setDeposito(hub.getDeposito());
        pedido.setCadHub(hub);

        logger.info("Processando pedido Hub #{} - Hub: {}", pedido.getCodigo(), hub.getNome());

        processarItensPedido(pedido);
    }

    private void processarItensPedido(Pedido pedido) throws Exception {
        List<PedidoItens> itens = pedidoItensDAO.getPedidoItens("", 
                " and usu_codemp = " + pedido.getEmpresa() + " and usu_codlan = " + pedido.getCodigo());

        if (itens == null || itens.isEmpty()) {
            logger.warn("Nenhum item encontrado para o pedido {}", pedido.getCodigo());
            return;
        }

        // Gera pedido no Sapiens
        String retorno = WsPedidoErp.gerarPedidoSapiens(pedido, itens);
        String numPedStr = WsSapiensBase.extrairValorTag(retorno, "numPed");
        String statusRetorno = WsSapiensBase.extrairValorTag(retorno, "retorno");
        String msgRet = WsSapiensBase.extrairValorTag(retorno, "msgRet");

        int pedidoNumero = 0;
        if ("OK".equals(msgRet) && !numPedStr.isEmpty()) {
            pedidoNumero = Integer.parseInt(numPedStr);
        }

        if (pedidoNumero > 0) {
            pedido.setPedido(pedidoNumero);
            pedido.setLogerp("Pedido gerado com sucesso " + pedidoNumero);
            pedido.setStatus("FECHADO");
            logger.info("Pedido {} gerado no Sapiens como #{}", pedido.getCodigo(), pedidoNumero);

            // Busca séries
            List<PedidoSerie> series = buscarSeries(pedido);

            // Emite nota fiscal
            int nota = emitirNotaFiscal(pedido, itens, series);
            pedido.setNota(nota);

            if (nota > 0) {
                pedido.setLogerp("Pedido " + pedidoNumero + " e Nota " + nota + " Emitida com sucesso");
                logger.info("Nota {} emitida para o pedido {}", nota, pedidoNumero);
            }

            // Atualiza tabelas
            if (pedidoDAO.atualizarPedido(pedido)) {
                pedidoItensDAO.atualizarPedido(pedido, itens);
                pedidoErpDAO.atualizarPedido(pedido);
                pedidoSerieDAO.atualizarPre(pedido, itens);
            }
        } else {
            pedido.setPedido(pedidoNumero);
            pedido.setLogerp(msgRet + " \n" + statusRetorno);
            pedido.setStatus("ERRO");
            pedidoDAO.atualizarPedido(pedido);
            logger.error("Falha ao gerar pedido {}: {} - {}", pedido.getCodigo(), msgRet, statusRetorno);
        }
    }

    private List<PedidoSerie> buscarSeries(Pedido pedido) throws SQLException {
        List<PedidoSerie> series = pedidoSerieDAO.getPedidoSeries("", 
                " and pre.usu_codhub = " + pedido.getHubcodigo() 
                + " and pre.usu_codemp = " + pedido.getEmpresa() 
                + " and pre.usu_pedcod = " + pedido.getCodigo());

        if (series == null) {
            series = new ArrayList<>();
        }

        if (!series.isEmpty()) {
            logger.info("Encontradas {} série(s) para o pedido {}", series.size(), pedido.getCodigo());
        }

        return series;
    }

    private int emitirNotaFiscal(Pedido pedido, List<PedidoItens> itens, List<PedidoSerie> series) throws Exception {
        pedido.setLogerp("Emitindo a nota fiscal para o Pedido " + pedido.getPedido());
        pedidoDAO.atualizarPedido(pedido);

        String retornoNota = WsNotaErp.gerarNotasSapiens(pedido, itens, series);
        String numNfv = WsSapiensBase.extrairValorTag(retornoNota, "numNfv");
        String mensagemRetorno = WsSapiensBase.extrairValorTag(retornoNota, "mensagemRetorno");
        String retorno = WsSapiensBase.extrairValorTag(retornoNota, "retorno");

        int nota = 0;
        try {
            if (!numNfv.isEmpty()) {
                nota = Integer.parseInt(numNfv);
            }
        } catch (NumberFormatException e) {
            logger.error("Valor de numNfv inválido: '{}'", numNfv);
        }

        if (nota <= 0) {
            pedido.setLogerp("Erro Nota Fiscal " + retorno + " - " + mensagemRetorno);
            pedido.setStatus("ERRO");
            pedidoDAO.atualizarPedido(pedido);
            logger.error("Falha ao emitir nota para o pedido {}: {}", pedido.getPedido(), retorno);
        }

        return nota;
    }

    /**
     * Ciclo 2: Busca chaves de acesso para pedidos FECHADO sem chave.
     */
    public void processarChaves() {
        try {
            logger.info("Iniciando ciclo de processamento de chaves...");

            List<Pedido> pedidos = pedidoDAO.getPedidos("",
                    " and usu_thubped.usu_staped = 'FECHADO'\n"
                    + "   and usu_thubped.usu_numnfv > 0\n"
                    + "   and (usu_thubped.usu_chvdoe is null or usu_thubped.usu_chvdoe = '')\n"
                    + " order by usu_thubped.usu_codlan");

            if (pedidos == null || pedidos.isEmpty()) {
                logger.debug("Nenhum pedido sem chave para processar.");
                return;
            }

            int atualizadas = 0;
            int pendentes = 0;
            logger.info("Encontrados {} pedido(s) sem chave de acesso.", pedidos.size());

            for (Pedido pedido : pedidos) {
                MDC.put("pedidoId", String.valueOf(pedido.getCodigo()));
                try {
                    String chave = notaFiscalChaveDAO.getChave("chave",
                            " and e140ide.codfil = " + pedido.getFilialhub()
                            + " and e140ide.numnfv = " + pedido.getNota());

                    if (chave != null && !chave.isEmpty()) {
                        pedido.setChave(chave);
                        pedidoDAO.atualizarPedido(pedido);
                        atualizadas++;
                        logger.info("Chave {} atribuída ao pedido {}", chave, pedido.getCodigo());
                    } else {
                        pendentes++;
                        logger.debug("Chave ainda não disponível para o pedido {}", pedido.getCodigo());
                    }
                } catch (Exception e) {
                    logger.error("Erro ao buscar chave do pedido {}: {}", pedido.getCodigo(), e.getMessage(), e);
                } finally {
                    MDC.remove("pedidoId");
                }
            }

            logger.info("Ciclo de chaves concluído: {} atualizada(s), {} pendente(s) de {} pedido(s)", atualizadas, pendentes, pedidos.size());

        } catch (Exception e) {
            logger.error("Erro no ciclo de processamento de chaves: {}", e.getMessage(), e);
        }
    }

    private void marcarErro(Pedido pedido, String mensagem) {
        try {
            pedido.setStatus("ERRO");
            pedido.setLogerp(mensagem);
            pedidoDAO.atualizarPedido(pedido);
        } catch (SQLException ex) {
            logger.error("Erro ao marcar pedido {} como ERRO: {}", pedido.getCodigo(), ex.getMessage(), ex);
        }
    }
}
