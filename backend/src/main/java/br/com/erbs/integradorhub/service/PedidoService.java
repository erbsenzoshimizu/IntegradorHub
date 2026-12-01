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
import br.com.erbs.integradorhub.webservice.SapiensNotaClient;
import br.com.erbs.integradorhub.webservice.SapiensPedidoClient;
import br.com.erbs.integradorhub.webservice.SapiensSoapBase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Servico de integracao de pedidos e notas fiscais com o Sapiens.
 * Substitui a logica do FrmIntegrar do ErbsNfce, em modo headless.
 *
 * Ciclo 1: Pedidos TRANSMITIDO -> geracao de pedido no Sapiens (status FECHADO, numped > 0, numnfv = 0)
 * Ciclo 2: Pedidos FECHADO sem nota -> emissao de NFC-e no Sapiens (numnfv > 0)
 * Ciclo 3: Pedidos FECHADO sem chave -> busca da chave de acesso em e140ide
 */
@Service
public class PedidoService {

    private static final Logger logger = LoggerFactory.getLogger(PedidoService.class);

    private final PedidoDAO pedidoDAO;
    private final PedidoItensDAO pedidoItensDAO;
    private final PedidoSerieDAO pedidoSerieDAO;
    private final HubDAO hubDAO;
    private final PedidoErpDAO pedidoErpDAO;
    private final NotaFiscalChaveDAO notaFiscalChaveDAO;
    private final SapiensPedidoClient sapiensPedidoClient;
    private final SapiensNotaClient sapiensNotaClient;

    public PedidoService(PedidoDAO pedidoDAO,
                                   PedidoItensDAO pedidoItensDAO,
                                   PedidoSerieDAO pedidoSerieDAO,
                                   HubDAO hubDAO,
                                   PedidoErpDAO pedidoErpDAO,
                                   NotaFiscalChaveDAO notaFiscalChaveDAO,
                                   SapiensPedidoClient sapiensPedidoClient,
                                   SapiensNotaClient sapiensNotaClient) {
        this.pedidoDAO = pedidoDAO;
        this.pedidoItensDAO = pedidoItensDAO;
        this.pedidoSerieDAO = pedidoSerieDAO;
        this.hubDAO = hubDAO;
        this.pedidoErpDAO = pedidoErpDAO;
        this.notaFiscalChaveDAO = notaFiscalChaveDAO;
        this.sapiensPedidoClient = sapiensPedidoClient;
        this.sapiensNotaClient = sapiensNotaClient;
    }

    /**
     * Ciclo 1: Processa pedidos transmitidos -> gera pedido no Sapiens.
     */
    public void processarPedidos() {
        try {
            logger.info("Iniciando ciclo de processamento de pedidos...");

            List<Pedido> pedidos = pedidoDAO.getPedidosTransmitidos();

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
        Hub hub = hubDAO.getHubByCodigo(pedido.getHubcodigo());
        if (hub == null || hub.getCodigo() <= 0) {
            logger.warn("Hub não encontrado para o pedido {} (hubcodigo={})", pedido.getCodigo(), pedido.getHubcodigo());
            return;
        }

        // Claim atômico: só prossegue se o status ainda for TRANSMITIDO
        pedido.setStatus("ENVIADO");
        pedido.setLogerp("Pedido no ERP " + pedido.getCodigo());
        int claimed = pedidoDAO.reservarPedido(pedido);
        if (claimed == 0) {
            logger.info("Pedido {} já reservado por outra instância, pulando", pedido.getCodigo());
            return;
        }

        pedido.setDeposito(hub.getDeposito());
        pedido.setCadHub(hub);

        logger.info("Processando pedido Hub #{} - Hub: {}", pedido.getCodigo(), hub.getNome());

        processarItensPedido(pedido);
    }

    private void processarItensPedido(Pedido pedido) throws Exception {
        List<PedidoItens> itens = pedidoItensDAO.getItensByPedido(pedido.getEmpresa(), pedido.getCodigo());

        if (itens == null || itens.isEmpty()) {
            logger.warn("Nenhum item encontrado para o pedido {}", pedido.getCodigo());
            return;
        }

        atribuirSequenciaSapiens(pedido.getCodigo(), itens);

        // Gera pedido no Sapiens
        String retorno = sapiensPedidoClient.gerarPedidoSapiens(pedido, itens);
        String numPedStr = SapiensSoapBase.extrairValorTag(retorno, "numPed");
        String statusRetorno = SapiensSoapBase.extrairValorTag(retorno, "retorno");
        String msgRet = SapiensSoapBase.extrairValorTag(retorno, "msgRet");

        int pedidoNumero = 0;
        if ("OK".equals(msgRet) && !numPedStr.isEmpty()) {
            pedidoNumero = Integer.parseInt(numPedStr);
        }

        if (pedidoNumero > 0) {
            pedido.setPedido(pedidoNumero);
            pedido.setLogerp("Pedido gerado com sucesso " + pedidoNumero);
            pedido.setStatus("FECHADO");
            logger.info("Pedido {} gerado no Sapiens como #{}", pedido.getCodigo(), pedidoNumero);

            // Atualiza tabelas (numped gravado, numnfv permanece 0 para o Ciclo 2)
            pedidoDAO.atualizarPedido(pedido);
            pedidoItensDAO.atualizarItens(pedido.getPedido(), pedido.getCodigo(), itens);
            pedidoErpDAO.atualizarPedido(pedido);
            atualizarSeries(pedido, itens);
        } else {
            pedido.setPedido(pedidoNumero);
            pedido.setLogerp(msgRet + " \n" + statusRetorno);
            pedido.setStatus("ERRO");
            pedidoDAO.atualizarPedido(pedido);
            logger.error("Falha ao gerar pedido {}: {} - {}", pedido.getCodigo(), msgRet, statusRetorno);
        }
    }

    private List<PedidoSerie> buscarSeries(Pedido pedido) {
        List<PedidoSerie> series = pedidoSerieDAO.getSeriesByPedidoCodigo(pedido.getCodigo());

        if (series == null) {
            series = new ArrayList<>();
        }

        if (!series.isEmpty()) {
            logger.info("Encontradas {} série(s) para o pedido {}", series.size(), pedido.getCodigo());
        }

        return series;
    }

    private void atualizarSeries(Pedido pedido, List<PedidoItens> itens) {
        try {
            pedidoSerieDAO.atualizarPreBatch(pedido.getPedido(), pedido.getCodigo(), itens);
        } catch (Exception e) {
            logger.warn("Falha ao atualizar séries do pedido {}: {}", pedido.getCodigo(), e.getMessage());
        }
    }

    /**
     * Ciclo 2: Emite nota fiscal para pedidos FECHADO com numped > 0 e sem numnfv.
     */
    public void processarNotas() {
        try {
            logger.info("Iniciando ciclo de processamento de notas...");

            List<Pedido> pedidos = pedidoDAO.getPedidosFechadosSemNota();

            if (pedidos == null || pedidos.isEmpty()) {
                logger.debug("Nenhum pedido FECHADO sem nota para processar.");
                return;
            }

            int sucesso = 0;
            int falha = 0;
            logger.info("Encontrados {} pedido(s) para emitir nota.", pedidos.size());

            for (Pedido pedido : pedidos) {
                MDC.put("pedidoId", String.valueOf(pedido.getCodigo()));
                try {
                    emitirNotaPedido(pedido);
                    sucesso++;
                } catch (Exception e) {
                    falha++;
                    logger.error("Erro ao emitir nota do pedido {}: {}", pedido.getCodigo(), e.getMessage(), e);
                    atualizarLogErro(pedido, "Erro na emissão da nota: " + e.getMessage());
                } finally {
                    MDC.remove("pedidoId");
                }
            }

            logger.info("Ciclo de notas concluído: {} sucesso(s), {} falha(s) de {} pedido(s)", sucesso, falha, pedidos.size());

        } catch (Exception e) {
            logger.error("Erro no ciclo de processamento de notas: {}", e.getMessage(), e);
        }
    }

    private void emitirNotaPedido(Pedido pedido) throws Exception {
        Hub hub = hubDAO.getHubByCodigo(pedido.getHubcodigo());
        if (hub == null || hub.getCodigo() <= 0) {
            logger.warn("Hub não encontrado para o pedido {} (hubcodigo={})", pedido.getCodigo(), pedido.getHubcodigo());
            return;
        }

        pedido.setDeposito(hub.getDeposito());
        pedido.setCadHub(hub);

        List<PedidoItens> itens = pedidoItensDAO.getItensByPedido(pedido.getEmpresa(), pedido.getCodigo());
        if (itens == null || itens.isEmpty()) {
            logger.warn("Nenhum item encontrado para o pedido {}", pedido.getCodigo());
            return;
        }

        atribuirSequenciaSapiens(pedido.getCodigo(), itens);

        List<PedidoSerie> series = buscarSeries(pedido);

        // Claim atômico: só prossegue se nenhuma outra instância já estiver emitindo
        pedido.setLogerp("Emitindo a nota fiscal para o Pedido " + pedido.getPedido());
        int claimed = pedidoDAO.reservarNota(pedido);
        if (claimed == 0) {
            logger.info("Nota do pedido {} já sendo emitida por outra instância, pulando", pedido.getCodigo());
            return;
        }

        String retornoNota = sapiensNotaClient.gerarNotasSapiens(pedido, itens, series);
        String numNfv = SapiensSoapBase.extrairValorTag(retornoNota, "numNfv");
        String mensagemRetorno = SapiensSoapBase.extrairValorTag(retornoNota, "mensagemRetorno");
        String retorno = SapiensSoapBase.extrairValorTag(retornoNota, "retorno");

        int nota = 0;
        try {
            if (!numNfv.isEmpty()) {
                nota = Integer.parseInt(numNfv);
            }
        } catch (NumberFormatException e) {
            logger.error("Valor de numNfv inválido: '{}'", numNfv);
        }

        if (nota > 0) {
            pedido.setNota(nota);
            pedido.setLogerp("Pedido " + pedido.getPedido() + " e Nota " + nota + " Emitida com sucesso");
            logger.info("Nota {} emitida para o pedido {}", nota, pedido.getPedido());
            pedidoDAO.atualizarPedido(pedido);
        } else {
            // Mantém FECHADO para retentativa no próximo ciclo
            pedido.setLogerp("Erro Nota Fiscal " + retorno + " - " + mensagemRetorno);
            pedidoDAO.atualizarPedido(pedido);
            logger.error("Falha ao emitir nota para o pedido {}: {} - {}", pedido.getPedido(), retorno, mensagemRetorno);
        }
    }

    /**
     * Ciclo 3: Busca chaves de acesso para pedidos FECHADO sem chave.
     */
    public void processarChaves() {
        try {
            logger.info("Iniciando ciclo de processamento de chaves...");

            List<Pedido> pedidos = pedidoDAO.getPedidosFechadosSemChave();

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
                    String chave = notaFiscalChaveDAO.getChaveByFilialAndNumero(pedido.getFilialhub(), pedido.getNota());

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

    /**
     * Atribui sequencia Sapiens (seqIpd) aos itens quando o campo usu_seqipd
     * do banco estiver zerado ou nulo. Reproduz o comportamento do ErbsNfce
     * original, que usava um contador incremental (1, 2, 3...) ao iterar os itens.
     *
     * <p>Para pedidos novos (Ciclo 1), o usu_seqipd e gravado por
     * {@link PedidoItensDAO#atualizarItens} apos a geracao no Sapiens, e o
     * Ciclo 2 le o valor de volta. Para pedidos antigos com usu_seqipd = 0,
     * o fallback incremental garante que o Sapiens receba uma sequencia valida.</p>
     */
    private void atribuirSequenciaSapiens(int pedidoCodigo, List<PedidoItens> itens) {
        boolean precisaFallback = itens.stream().anyMatch(i -> i.getSequenciaSapiens() == null || i.getSequenciaSapiens() == 0);
        if (precisaFallback) {
            int seq = 0;
            for (PedidoItens item : itens) {
                if (item.getCodigo() > 0) {
                    seq++;
                    item.setSequenciaSapiens(seq);
                }
            }
            logger.info("Pedido {}: sequenciaSapiens atribuida via fallback incremental para {} item(ns)", pedidoCodigo, seq);
        }
    }

    private void marcarErro(Pedido pedido, String mensagem) {
        try {
            pedido.setStatus("ERRO");
            pedido.setLogerp(mensagem);
            pedidoDAO.atualizarPedido(pedido);
        } catch (Exception ex) {
            logger.error("Erro ao marcar pedido {} como ERRO: {}", pedido.getCodigo(), ex.getMessage(), ex);
        }
    }

    private void atualizarLogErro(Pedido pedido, String mensagem) {
        try {
            pedido.setLogerp(mensagem);
            pedidoDAO.atualizarPedido(pedido);
        } catch (Exception ex) {
            logger.error("Erro ao atualizar log do pedido {}: {}", pedido.getCodigo(), ex.getMessage(), ex);
        }
    }
}
