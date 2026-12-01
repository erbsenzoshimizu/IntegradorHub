package br.com.erbs.integradorhub.nfce;

import br.com.erbs.integradorhub.nfce.bean.Pedido;
import br.com.erbs.integradorhub.nfce.bean.PedidoItens;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/**
 * Web Service de geração de pedidos de venda no Sapiens (Senior G5).
 * Operação: GravarPedidos_11
 * Endpoint: sapiens_Synccom_senior_g5_co_mcm_ven_pedidos
 */
@Component
public class SapiensPedidoClient extends SapiensSoapBase {

    private static final Logger logger = LoggerFactory.getLogger(SapiensPedidoClient.class);

    private static final String ENDPOINT = "sapiens_Synccom_senior_g5_co_mcm_ven_pedidos";
    private static final String OPERACAO = "GravarPedidos_11";
    private static final Locale PT_BR = new Locale("pt", "BR");

    private static String formatarDouble(double valor) {
        DecimalFormat fmt = new DecimalFormat("0.00", new DecimalFormatSymbols(PT_BR));
        return fmt.format(valor);
    }

    public String gerarPedidoSapiens(Pedido pedido, List<PedidoItens> pedidoItens) throws Exception {
        SOAPMessage message = criarMensagem();
        SOAPElement operacao = criarOperacao(message, OPERACAO);

        addElement(operacao, "user", getUser());
        addElement(operacao, "password", getPassword());
        addElement(operacao, "encryption", "0");

        SOAPElement parameters = operacao.addChildElement("parameters");
        SOAPElement ped = parameters.addChildElement("pedido");

        addElement(ped, "opeExe", "I");
        addElement(ped, "codEmp", "1");
        addElement(ped, "codFil", "1");
        addElement(ped, "codCli", String.valueOf(pedido.getCliente()));
        addElement(ped, "tipPed", "1");
        addElement(ped, "tnsPro", pedido.getCadHub().getTransacaoPedidoNFCe());
        addElement(ped, "obsPed", pedido.getObservacao());
        addElement(ped, "prcPed", "1");
        addElement(ped, "fecPed", "S");
        addElement(ped, "pedBlo", "N");
        addElement(ped, "codCpg", pedido.getCondicaopagamento());
        addElement(ped, "codFpg", pedido.getFormapagamento());
        addElement(ped, "codRep", String.valueOf(pedido.getRepresentante()));
        addElement(ped, "pedCli", " PEDWEB " + pedido.getCodigo());
        addElement(ped, "sigInt", "ERBS");
        addElement(ped, "pgtAnt", "N");
        addElement(ped, "codTra", "204");
        addElement(ped, "cifFob", "X");

        if (pedido.getDiavencimento() > 0) {
            SOAPElement usuario = ped.addChildElement("usuario");
            addElement(usuario, "cmpUsu", "usu_empdes");
            addElement(usuario, "vlrUsu", "1");
            addElement(usuario, "cmpUsu", "usu_fildes");
            addElement(usuario, "vlrUsu", String.valueOf(pedido.getFilialhub()));
            addElement(usuario, "cmpUsu", "USU_DiaVct");
            addElement(usuario, "vlrUsu", String.valueOf(pedido.getDiavencimento()));
            addElement(usuario, "cmpUsu", "usu_codhub");
            addElement(usuario, "vlrUsu", String.valueOf(pedido.getHubcodigo()));
            addElement(usuario, "cmpUsu", "usu_pedwebid");
            addElement(usuario, "vlrUsu", String.valueOf(pedido.getCodigo()));
            addElement(usuario, "cmpUsu", "usu_libped");
            addElement(usuario, "vlrUsu", "G");
            addElement(usuario, "cmpUsu", "usu_libweb");
            addElement(usuario, "vlrUsu", "N");
            addElement(usuario, "cmpUsu", "usu_tippedhub");
            addElement(usuario, "vlrUsu", "PEDIDO");
            addElement(usuario, "cmpUsu", "usu_stapedhub");
            addElement(usuario, "vlrUsu", "G");
            addElement(usuario, "cmpUsu", "usu_codhubven");
            addElement(usuario, "vlrUsu", String.valueOf(pedido.getVendedor()));
            addElement(usuario, "cmpUsu", "usu_cattef");
            addElement(usuario, "vlrUsu", pedido.getCodigoautorizacao());
            addElement(usuario, "cmpUsu", "usu_nsutef");
            addElement(usuario, "vlrUsu", pedido.getIdPedidoProcessamento());
            addElement(usuario, "cmpUsu", "usu_idtef");
            addElement(usuario, "vlrUsu", pedido.getIdPedidoTef());
        }

        addElement(ped, "temPar", "N");
        addElement(ped, "indSig", "N");
        addElement(ped, "acePar", "N");
        addElement(ped, "ignorarErrosPedidos", "N");
        addElement(ped, "ignorarErrosItens", "N");
        addElement(ped, "inserirApenasPedidoCompleto", "N");
        addElement(ped, "ignorarErrosParcela", "N");
        addElement(ped, "IgnorarPedidoBloqueado", "N");

        for (PedidoItens item : pedidoItens) {
            if (item.getCodigo() > 0) {
                String qtdPed = formatarDouble(item.getQuantidade());
                String preVen = item.getPrecovenda() > 0 ? formatarDouble(item.getPrecovenda()) : "0";
                String preUni = item.getValortotal() > 0 ? formatarDouble(item.getValortotal()) : "0";

                SOAPElement produto = ped.addChildElement("produto");
                addElement(produto, "opeExe", "I");
                addElement(produto, "seqIpd", String.valueOf(item.getSequenciaSapiens()));
                addElement(produto, "tnsPro", pedido.getCadHub().getTransacaoPedidoNFCe());
                addElement(produto, "codPro", item.getProduto());
                addElement(produto, "codDer", item.getDerivacao());
                addElement(produto, "qtdPed", qtdPed);
                addElement(produto, "codTpr", pedido.getTabela());
                addElement(produto, "perAcr", "0");
                addElement(produto, "perOfe", "0");
                addElement(produto, "perDsc", "0");
                addElement(produto, "perCom", "0");
                addElement(produto, "preUni", preVen);
                addElement(produto, "codDep", pedido.getDeposito());

                SOAPElement usuarioItem = produto.addChildElement("usuario");
                addElement(usuarioItem, "cmpUsu", "usu_vlrpro");
                addElement(usuarioItem, "vlrUsu", preUni);
            }
        }

        message.saveChanges();

        logger.info("Gerando pedido no Sapiens para o pedido Hub #{}", pedido.getCodigo());
        return chamarSapiens(message, ENDPOINT);
    }
}
