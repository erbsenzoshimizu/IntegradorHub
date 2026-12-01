package br.com.erbs.integradorhub.webservice;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Payload do endpoint sendText da API de WhatsApp.
 * Os nomes JSON seguem o contrato da API (SessionName com S maiusculo).
 */
public class WhatsAppMensagem {

    @JsonProperty("SessionName")
    private String sessionName;

    @JsonProperty("phonefull")
    private String phonefull;

    @JsonProperty("msg")
    private String msg;

    public String getSessionName() {
        return sessionName;
    }

    public void setSessionName(String sessionName) {
        this.sessionName = sessionName;
    }

    public String getPhonefull() {
        return phonefull;
    }

    public void setPhonefull(String phonefull) {
        this.phonefull = phonefull;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }
}
