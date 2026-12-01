package br.com.erbs.integradorhub.webservice;

import br.com.erbs.integradorhub.dao.NotaFiscalSaidaDAO;
import br.com.erbs.integradorhub.util.ConfigLoader;
import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPMessage;
import jakarta.xml.soap.SOAPPart;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.Dispatch;
import jakarta.xml.ws.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.CDATASection;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.namespace.QName;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

@Component
public class WebServiceSDE {

    private static final Logger logger = LoggerFactory.getLogger(WebServiceSDE.class);

    private final String BASE_URL = ConfigLoader.get("urlSdeWS");
    private static final String NAMESPACE = "http://www.senior.com.br/nfe";
    private final String USER = ConfigLoader.get("wsUser");
    private final String PASSWORD = ConfigLoader.get("wsPassword");

    private Dispatch<SOAPMessage> createDispatch(String endpoint) throws Exception {
        URL url = new URL(BASE_URL + "?wsdl");
        QName serviceName = new QName(NAMESPACE, "IntegracaoDocumentoServico");
        Service service = Service.create(url, serviceName);
        QName portQName = new QName(NAMESPACE, "BasicHttpBinding_IIntegracaoDocumento");
        Dispatch<SOAPMessage> dispatch = service.createDispatch(portQName, SOAPMessage.class, Service.Mode.MESSAGE);

        // Configura o BindingProvider para garantir o uso do SOAPAction
        BindingProvider bp = (BindingProvider) dispatch;
        bp.getRequestContext().put(BindingProvider.SOAPACTION_USE_PROPERTY, true);
        return dispatch;
    }

    private SOAPMessage createSoapMessage(String operation, String[][] parameters) throws Exception {
        // 1) Cria a mensagem e ajusta prefixes
        MessageFactory factory = MessageFactory.newInstance();
        SOAPMessage soapMessage = factory.createMessage();
        SOAPPart part = soapMessage.getSOAPPart();
        SOAPEnvelope env = part.getEnvelope();
        env.setPrefix("soapenv");
        env.getHeader().setPrefix("soapenv");
        env.getBody().setPrefix("soapenv");

        // 2) Monta o corpo <nfe:AutorizarDocumento>
        SOAPBody body = env.getBody();
        SOAPElement root = body.addChildElement(operation, "nfe", NAMESPACE);

        // 3) Para cada parâmetro, insere como nó normal ou CDATA no caso de "xml"
        Document doc = part; // o SOAPPart também implementa org.w3c.dom.Document
        for (String[] param : parameters) {
            String name = param[0], value = param[1];
            SOAPElement el = root.addChildElement(name, "nfe", NAMESPACE);

            if ("xml".equals(name)) {
                // value aqui deve ser só o xml puro, sem <![CDATA[…]]>
                CDATASection cdata = doc.createCDATASection(value);
                el.appendChild(cdata);
            } else {
                el.setTextContent(value);
            }
        }

        // 4) Ajusta o SOAPAction
        String soapAction = NAMESPACE + "/IIntegracaoDocumento/" + operation;
        soapMessage.getMimeHeaders().addHeader("SOAPAction", soapAction);

        soapMessage.saveChanges();
        return soapMessage;
    }

    public boolean autorizarDocumento(String xml, String cnpjFilial) {
        try {
            Dispatch<SOAPMessage> dispatch = createDispatch("AutorizarDocumento");

            // Define o SOAPAction explicitamente no BindingProvider
            BindingProvider bp = (BindingProvider) dispatch;
            bp.getRequestContext().put(BindingProvider.SOAPACTION_URI_PROPERTY, NAMESPACE + "/IIntegracaoDocumento/AutorizarDocumento");

            String[][] params = {
                {"usuario", USER},
                {"senha", PASSWORD},
                {"cnpjFilial", cnpjFilial},
                {"xml", xml},
                {"identificacaoGerador", "ERP Senior"}
            };

            SOAPMessage request = createSoapMessage("AutorizarDocumento", params);

            // Removido dump de credenciais/XML por segurança - habilitar apenas em debug se necessário
            // ByteArrayOutputStream otp = new ByteArrayOutputStream();
            // request.writeTo(otp);
            // System.out.println(new String(otp.toByteArray(), StandardCharsets.UTF_8));

            SOAPMessage response = dispatch.invoke(request);

            Map<String, String> resposta = new HashMap<>();
            SOAPBody responseBody = response.getSOAPBody();

            NodeList nodes;

            nodes = responseBody.getElementsByTagNameNS("*", "Sucesso");
            if (nodes.getLength() > 0) {
                resposta.put("Sucesso", nodes.item(0).getTextContent());
            }

            nodes = responseBody.getElementsByTagNameNS("*", "Mensagem");
            if (nodes.getLength() > 0) {
                resposta.put("Mensagem", nodes.item(0).getTextContent());
            }

            nodes = responseBody.getElementsByTagNameNS("*", "ProtocoloAutorizacao");
            if (nodes.getLength() > 0) {
                resposta.put("ProtocoloAutorizacao", nodes.item(0).getTextContent());
            }

            nodes = responseBody.getElementsByTagNameNS("*", "DataAutorizacao");
            if (nodes.getLength() > 0) {
                resposta.put("DataAutorizacao", nodes.item(0).getTextContent());
            }

            nodes = responseBody.getElementsByTagNameNS("*", "ChaveDocumento");
            if (nodes.getLength() > 0) {
                resposta.put("ChaveDocumento", nodes.item(0).getTextContent());
            }

            if ("true".equals(resposta.get("Sucesso"))) {
                NotaFiscalSaidaDAO.autorizar(resposta);

                logger.info("Documento autorizado com sucesso.");
                return true;
            } else if ("false".equals(resposta.get("Sucesso"))) {
                logger.error("Erro ao autorizar documento: " + resposta.get("Mensagem"));
                return false;
            } else {
                logger.error("Resposta sem status definido.");
                return false;
            }

        } catch (Exception e) {
            logger.error("Erro ao acessar o WebService do eDocs: " + e.getMessage(), e);
            return false;
        }
    }
}
