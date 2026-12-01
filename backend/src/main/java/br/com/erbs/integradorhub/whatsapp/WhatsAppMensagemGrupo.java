package br.com.erbs.integradorhub.webservice;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Payload do endpoint sendTextGrupo da API de WhatsApp.
 */
public class WhatsAppMensagemGrupo {

    @JsonProperty("SessionName")
    private String sessionName;

    @JsonProperty("groupId")
    private String groupId;

    @JsonProperty("msg")
    private String msg;

    public String getSessionName() {
        return sessionName;
    }

    public void setSessionName(String sessionName) {
        this.sessionName = sessionName;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }
}
