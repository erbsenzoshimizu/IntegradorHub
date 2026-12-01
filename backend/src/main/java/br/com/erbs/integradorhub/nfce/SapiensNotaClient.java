package br.com.erbs.integradorhub.nfce;

import br.com.erbs.integradorhub.nfce.bean.Pedido;
import br.com.erbs.integradorhub.nfce.bean.PedidoItens;
import br.com.erbs.integradorhub.nfce.bean.PedidoSerie;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Web Service de geração de notas fiscais de saída (NFC-e) no Sapiens (Senior G5).
 * Operação: GravarNotasFiscaisSaida
 * Endpoint: sapiens_Synccom_senior_g5_co_mcm_ven_notafiscal
 */
@Component
public class SapiensNotaClient extends SapiensSoapBase {

    private static final Logger logger = LoggerFactory.getLogger(SapiensNotaClient.class);

    private static final String ENDPOINT = "sapiens_Synccom_senior_g5_co_mcm_ven_notafiscal";
    private static final String OPERACAO = "GravarNotasFiscaisSaida";
    private static final String DATE_FORMAT = "dd/MM/yyyy";
    private static final Locale PT_BR = new Locale("pt", "BR");

    private static String formatarDouble(double valor) {
        DecimalFormat fmt = new DecimalFormat("0.00", new DecimalFormatSymbols(PT_BR));
        return fmt.format(valor);
    }

    public String gerarNotasSapiens(Pedido pedido, List<PedidoItens> pedidoItens, List<PedidoSerie> series) throws Exception {
        String dataEmissao = new SimpleDateFormat(DATE_FORMAT).format(new Date());

        SOAPMessage message = criarMensagem();
        SOAPElement operacao = criarOperacao(message, OPERACAO);

        addElement(operacao, "user", getUser());
        addElement(operacao, "password", getPassword());
        addElement(operacao, "encryption", "0");

        SOAPElement parameters = operacao.addChildElement("parameters");
        SOAPElement dadosGerais = parameters.addChildElement("dadosGerais");

        addElement(dadosGerais, "codEmp", "1");
        addElement(dadosGerais, "codFil", String.valueOf(pedido.getCadHub().getFilial()));
        addElement(dadosGerais, "codCli", String.valueOf(pedido.getCliente()));
        addElement(dadosGerais, "codSnf", "NFC");
        addElement(dadosGerais, "codEdc", "65");
        addElement(dadosGerais, "datEmi", dataEmissao);
        addElement(dadosGerais, "datSai", dataEmissao);
        addElement(dadosGerais, "tnsPro", pedido.getCadHub().getTransacaoNFCe());
        addElement(dadosGerais, "tipNfs", "1");
        addElement(dadosGerais, "codFpg", pedido.getFormapagamento());
        addElement(dadosGerais, "codCpg", pedido.getCondicaopagamento());
        addElement(dadosGerais, "codRep", String.valueOf(pedido.getRepresentante()));
        addElement(dadosGerais, "cifFob", "X");
        addElement(dadosGerais, "indPre", "1");
        addElement(dadosGerais, "obsNfv", "nota de consumidor final ");

        for (PedidoItens item : pedidoItens) {
            SOAPElement produtos = dadosGerais.addChildElement("produtos");
            addElement(produtos, "codDep", pedido.getDeposito());
            addElement(produtos, "codDer", item.getDerivacao());
            addElement(produtos, "codPro", item.getProduto());
            addElement(produtos, "tnsPro", pedido.getCadHub().getTransacaoNFCe());
            addElement(produtos, "codTpr", pedido.getTabela());
            addElement(produtos, "numPed", String.valueOf(pedido.getPedido()));
            addElement(produtos, "filPed", String.valueOf(pedido.getCadHub().getFilial()));
            addElement(produtos, "seqIpd", String.valueOf(item.getSequenciaSapiens()));
            addElement(produtos, "qtdFat", formatarDouble(item.getQuantidade()));

            for (PedidoSerie serie : series) {
                if (serie.getProduto() != null && serie.getProduto().equals(item.getProduto())) {
                    SOAPElement loteSerie = produtos.addChildElement("loteSerie");
                    addElement(loteSerie, "codDep", pedido.getDeposito());
                    addElement(loteSerie, "numSep", serie.getSerie());
                    addElement(loteSerie, "qtdEst", "1");
                }
            }
        }

        addElement(parameters, "fecNot", "1");
        addElement(parameters, "gerarDocumentoEletronico", "1");
        addElement(parameters, "tipoProcessamento", "1");

        message.saveChanges();

        logger.info("Gerando nota fiscal no Sapiens para o pedido #{}", pedido.getPedido());
        return chamarSapiens(message, ENDPOINT);
    }
}
