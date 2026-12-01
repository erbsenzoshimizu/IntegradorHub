package br.com.erbs.integradorhub.webservice;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Retorno da API de WhatsApp (sendText / sendTextGrupo).
 * erro=true indica erro funcional (ex: numero invalido) — retentar nao adianta.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class WhatsAppRetorno {

    @JsonProperty("erro")
    private boolean erro;

    @JsonProperty("status")
    private int status;

    @JsonProperty("msgID")
    private String msgID;

    @JsonProperty("message")
    private String message;

    public boolean isErro() {
        return erro;
    }

    public void setErro(boolean erro) {
        this.erro = erro;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getMsgID() {
        return msgID;
    }

    public void setMsgID(String msgID) {
        this.msgID = msgID;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
