package br.com.erbs.integradorhub.webservice;

import br.com.erbs.integradorhub.bean.ZapSend;
import br.com.erbs.integradorhub.bean.ZapSendGrupo;
import br.com.erbs.integradorhub.bean.ZapStatus;
import br.com.erbs.integradorhub.util.ConfigLoader;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Cliente da API ConnectZap (envio de mensagens WhatsApp).
 *
 * <p>Porta a logica do {@code SendMessageConectaZap} do sistema ErbsNfce,
 * usando {@link HttpClient} do Java 17 e Jackson (ja disponiveis no projeto).</p>
 *
 * <p>Quando a API responde HTTP de erro mas com corpo JSON valido, o status
 * e devolvido normalmente para o chamador decidir pelo flag {@code erro}
 * (erro funcional, ex: numero invalido). Excecao so e lancada em falha de
 * rede/timeout ou corpo nao parseavel — tratada como falha tecnica retentavel.</p>
 */
public class ConnectZapClient {

    private static final Logger logger = LoggerFactory.getLogger(ConnectZapClient.class);

    private static final int TIMEOUT_SEGUNDOS = 15;

    private static final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(TIMEOUT_SEGUNDOS))
            .build();

    private static final ObjectMapper mapper = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    /**
     * Envia mensagem de texto para um numero individual (sendText).
     */
    public static ZapStatus enviarTexto(String phonefull, String msg) throws Exception {
        ZapSend payload = new ZapSend();
        payload.setSessionName(ConfigLoader.get("connectzapSession"));
        payload.setPhonefull(phonefull);
        payload.setMsg(msg);
        return enviar(ConfigLoader.get("connectzapUrl"), payload);
    }

    /**
     * Envia mensagem de texto para um grupo (sendTextGrupo).
     */
    public static ZapStatus enviarTextoGrupo(String groupId, String msg) throws Exception {
        ZapSendGrupo payload = new ZapSendGrupo();
        payload.setSessionName(ConfigLoader.get("connectzapSession"));
        payload.setGroupId(groupId);
        payload.setMsg(msg);
        return enviar(ConfigLoader.get("connectzapUrlGrupo"), payload);
    }

    private static ZapStatus enviar(String url, Object payload) throws Exception {
        String json = mapper.writeValueAsString(payload);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(TIMEOUT_SEGUNDOS))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        String body = response.body();

        logger.debug("ConnectZap HTTP {} - resposta: {}", response.statusCode(), body);

        if (response.statusCode() >= 400) {
            ZapStatus statusErro = tentarParseStatus(body);
            if (statusErro != null) {
                return statusErro;
            }
            throw new Exception("Erro HTTP " + response.statusCode() + " ao consumir ConnectZap: " + body);
        }

        ZapStatus status = tentarParseStatus(body);
        if (status == null) {
            throw new Exception("Resposta da ConnectZap nao parseavel: " + body);
        }
        return status;
    }

    /**
     * Faz o parse do retorno, que pode vir na raiz ou aninhado no objeto "Status".
     * Retorna null se o corpo nao for um JSON valido.
     */
    static ZapStatus tentarParseStatus(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonNode root = mapper.readTree(body);
            JsonNode statusNode = root.has("Status") ? root.get("Status") : root;
            return mapper.treeToValue(statusNode, ZapStatus.class);
        } catch (Exception e) {
            logger.warn("Falha ao interpretar retorno da ConnectZap: {} - corpo: {}", e.getMessage(), body);
            return null;
        }
    }
}
