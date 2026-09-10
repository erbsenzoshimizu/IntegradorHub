package br.com.erbs.integradorhub.webservice;

import br.com.erbs.integradorhub.util.ConfigLoader;
import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.MimeHeaders;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPConnection;
import jakarta.xml.soap.SOAPConnectionFactory;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;

/**
 * Base para chamadas SOAP aos web services do Sapiens (Senior G5).
 * As mensagens são construídas via SAAJ (SOAPMessage) e enviadas via SOAPConnection.
 */
public abstract class WsSapiensBase {

    private static final Logger logger = LoggerFactory.getLogger(WsSapiensBase.class);

    protected static final String NS_SER = "ser";
    protected static final String NS_URI = "http://services.senior.com.br";

    protected static String getHost() {
        return ConfigLoader.get("sapiensHost");
    }

    protected static String getPort() {
        return ConfigLoader.get("sapiensPort");
    }

    protected static String getUser() {
        return ConfigLoader.get("sapiensUser");
    }

    protected static String getPassword() {
        return ConfigLoader.get("sapiensPassword");
    }

    protected static String getBaseUrl() {
        return "http://" + getHost() + ":" + getPort() + "/g5-senior-services/";
    }

    /**
     * Cria uma nova SOAPMessage com o envelope e namespace 'ser' já configurados.
     * O body estará vazio, pronto para adicionar a operação.
     */
    protected static SOAPMessage criarMensagem() throws SOAPException {
        MessageFactory factory = MessageFactory.newInstance();
        SOAPMessage message = factory.createMessage();
        SOAPEnvelope envelope = message.getSOAPPart().getEnvelope();
        envelope.addNamespaceDeclaration(NS_SER, NS_URI);
        message.saveChanges();
        return message;
    }

    /**
     * Cria o elemento raiz da operação no body (ex: ser:GravarPedidos_11).
     */
    protected static SOAPElement criarOperacao(SOAPMessage message, String operacao) throws SOAPException {
        SOAPBody body = message.getSOAPBody();
        return body.addChildElement(operacao, NS_SER, NS_URI);
    }

    /**
     * Adiciona um elemento de texto simples a um parent.
     * Se valor for null, adiciona string vazia.
     */
    protected static SOAPElement addElement(SOAPElement parent, String nome, String valor) throws SOAPException {
        SOAPElement el = parent.addChildElement(nome);
        el.addTextNode(valor == null ? "" : valor);
        return el;
    }

    /**
     * Adiciona um elemento de texto simples a um parent (versão int).
     */
    protected static SOAPElement addElement(SOAPElement parent, String nome, int valor) throws SOAPException {
        return addElement(parent, nome, String.valueOf(valor));
    }

    /**
     * Adiciona um elemento de texto simples a um parent (versão double formatado).
     */
    protected static SOAPElement addElement(SOAPElement parent, String nome, double valor, String formato) throws SOAPException {
        java.text.DecimalFormat fmt = new java.text.DecimalFormat(formato,
                java.text.DecimalFormatSymbols.getInstance(new java.util.Locale("pt", "BR")));
        return addElement(parent, nome, fmt.format(valor));
    }

    /**
     * Envia uma SOAPMessage ao Sapiens e retorna o XML de resposta como String.
     * Em caso de erro, loga a requisição completa em ERROR (não só em DEBUG).
     */
    protected static String chamarSapiens(SOAPMessage message, String endpoint) throws Exception {
        String url = getBaseUrl() + endpoint;
        logger.info("Chamando Sapiens: {}", url);

        if (logger.isDebugEnabled()) {
            logger.debug("Requisição: {}", mensagemParaString(message));
        }

        long inicio = System.currentTimeMillis();
        SOAPConnectionFactory soapConnectionFactory = SOAPConnectionFactory.newInstance();
        SOAPConnection soapConnection = soapConnectionFactory.createConnection();
        try {
            SOAPMessage response = soapConnection.call(message, url);
            String resposta = mensagemParaString(response);
            long duracao = System.currentTimeMillis() - inicio;

            logger.info("Resposta Sapiens em {} ms (endpoint={})", duracao, endpoint);
            logger.debug("Conteúdo resposta: {}", resposta);
            return resposta;
        } catch (Exception e) {
            long duracao = System.currentTimeMillis() - inicio;
            logger.error("Erro ao chamar Sapiens após {} ms (endpoint={}): {}", duracao, endpoint, e.getMessage(), e);
            try {
                logger.error("Requisição que falhou: {}", mensagemParaString(message));
            } catch (Exception ex) {
                logger.error("Não foi possível serializar a requisição que falhou: {}", ex.getMessage());
            }
            throw e;
        } finally {
            soapConnection.close();
        }
    }

    /**
     * Extrai o valor de texto de uma tag no XML de resposta (busca por nome local, ignorando namespace).
     */
    public static String extrairValorTag(String xml, String tag) {
        try {
            MessageFactory factory = MessageFactory.newInstance();
            SOAPMessage msg = factory.createMessage(new MimeHeaders(),
                    new java.io.ByteArrayInputStream(xml.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            Document doc = msg.getSOAPBody().getOwnerDocument();
            NodeList nodes = doc.getElementsByTagNameNS("*", tag);
            if (nodes.getLength() > 0) {
                return nodes.item(0).getTextContent().trim();
            }
        } catch (Exception e) {
            logger.error("Erro ao extrair tag '{}': {}", tag, e.getMessage());
        }
        return "";
    }

    /**
     * Converte uma SOAPMessage em String.
     */
    protected static String mensagemParaString(SOAPMessage message) throws Exception {
        StringWriter sw = new StringWriter();
        TransformerFactory tf = TransformerFactory.newInstance();
        Transformer transformer = tf.newTransformer();
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.transform(new DOMSource(message.getSOAPPart()), new StreamResult(sw));
        return sw.toString();
    }
}
