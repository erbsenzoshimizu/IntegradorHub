package br.com.erbs.integradorhub.comprova;

import java.util.Date;

/**
 * Nota fiscal pendente de comprova (confirmacao de entrega via WhatsApp).
 *
 * <p>O campo {@code tentativas} carrega o valor atual de {@code e140nfv.usu_frepes},
 * codificado assim: 0 = pendente, 1 = enviado com sucesso,
 * -1..-(N-1) = tentativas com falha (retenta), -N = desistiu.</p>
 */
public class NotaComprova {

    private Integer empresa = 0;
    private Integer filial = 0;
    private Integer cliente = 0;
    private Integer nota = 0;
    private String serie;
    private Date emissao;
    private Integer representante = 0;
    private String telefone;
    private String nomeCliente;
    private String chave;
    private Integer tentativas = 0;

    public Integer getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Integer empresa) {
        this.empresa = empresa;
    }

    public Integer getFilial() {
        return filial;
    }

    public void setFilial(Integer filial) {
        this.filial = filial;
    }

    public Integer getCliente() {
        return cliente;
    }

    public void setCliente(Integer cliente) {
        this.cliente = cliente;
    }

    public Integer getNota() {
        return nota;
    }

    public void setNota(Integer nota) {
        this.nota = nota;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public Date getEmissao() {
        return emissao;
    }

    public void setEmissao(Date emissao) {
        this.emissao = emissao;
    }

    public Integer getRepresentante() {
        return representante;
    }

    public void setRepresentante(Integer representante) {
        this.representante = representante;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getNomeCliente() {
        return nomeCliente;
    }

    public void setNomeCliente(String nomeCliente) {
        this.nomeCliente = nomeCliente;
    }

    public String getChave() {
        return chave;
    }

    public void setChave(String chave) {
        this.chave = chave;
    }

    public Integer getTentativas() {
        return tentativas;
    }

    public void setTentativas(Integer tentativas) {
        this.tentativas = tentativas;
    }
}
