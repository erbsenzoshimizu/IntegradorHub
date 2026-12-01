package br.com.erbs.integradorhub.nfce.bean;

import java.util.Date;

public class Pedido {

    private Integer codigo = 0;
    private Integer pedido = 0;
    private Integer nota = 0;
    private Integer empresa = 0;
    private Integer filial = 0;
    private Integer filialhub = 0;
    private Integer cliente = 0;
    private Integer representante = 0;
    private Integer vendedor = 0;
    private Integer hubcodigo = 0;
    private Integer codigoprevenda = 0;
    private Integer codigotransportadora = 0;
    private Double valorbruto = 0.0;
    private Double valorliquido = 0.0;
    private String formapagamento;
    private String condicaopagamento;
    private String observacao;
    private String tabela;
    private Date emissao;
    private Integer diavencimento = 0;
    private String deposito;
    private String chave;

    private String status;
    private String logerp;

    private String idPedidoTef;
    private String idPedidoProcessamento;
    private String codigoautorizacao;

    private Hub cadHub;

    public Integer getCodigo() { return codigo; }
    public void setCodigo(Integer codigo) { this.codigo = codigo; }

    public Integer getPedido() { return pedido; }
    public void setPedido(Integer pedido) { this.pedido = pedido; }

    public Integer getNota() { return nota; }
    public void setNota(Integer nota) { this.nota = nota; }

    public Integer getEmpresa() { return empresa; }
    public void setEmpresa(Integer empresa) { this.empresa = empresa; }

    public Integer getFilial() { return filial; }
    public void setFilial(Integer filial) { this.filial = filial; }

    public Integer getFilialhub() { return filialhub; }
    public void setFilialhub(Integer filialhub) { this.filialhub = filialhub; }

    public Integer getCliente() { return cliente; }
    public void setCliente(Integer cliente) { this.cliente = cliente; }

    public Integer getRepresentante() { return representante; }
    public void setRepresentante(Integer representante) { this.representante = representante; }

    public Integer getVendedor() { return vendedor; }
    public void setVendedor(Integer vendedor) { this.vendedor = vendedor; }

    public Integer getHubcodigo() { return hubcodigo; }
    public void setHubcodigo(Integer hubcodigo) { this.hubcodigo = hubcodigo; }

    public Integer getCodigoprevenda() { return codigoprevenda; }
    public void setCodigoprevenda(Integer codigoprevenda) { this.codigoprevenda = codigoprevenda; }

    public Integer getCodigotransportadora() { return codigotransportadora; }
    public void setCodigotransportadora(Integer codigotransportadora) { this.codigotransportadora = codigotransportadora; }

    public Double getValorbruto() { return valorbruto; }
    public void setValorbruto(Double valorbruto) { this.valorbruto = valorbruto; }

    public String getFormapagamento() { return formapagamento; }
    public void setFormapagamento(String formapagamento) { this.formapagamento = formapagamento; }

    public String getCondicaopagamento() { return condicaopagamento; }
    public void setCondicaopagamento(String condicaopagamento) { this.condicaopagamento = condicaopagamento; }

    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }

    public Double getValorliquido() { return valorliquido; }
    public void setValorliquido(Double valorliquido) { this.valorliquido = valorliquido; }

    public String getTabela() { return tabela; }
    public void setTabela(String tabela) { this.tabela = tabela; }

    public Date getEmissao() { return emissao; }
    public void setEmissao(Date emissao) { this.emissao = emissao; }

    public Integer getDiavencimento() { return diavencimento; }
    public void setDiavencimento(Integer diavencimento) { this.diavencimento = diavencimento; }

    public String getDeposito() { return deposito; }
    public void setDeposito(String deposito) { this.deposito = deposito; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLogerp() { return logerp; }
    public void setLogerp(String logerp) { this.logerp = logerp; }

    public String getIdPedidoTef() { return idPedidoTef; }
    public void setIdPedidoTef(String idPedidoTef) { this.idPedidoTef = idPedidoTef; }

    public String getIdPedidoProcessamento() { return idPedidoProcessamento; }
    public void setIdPedidoProcessamento(String idPedidoProcessamento) { this.idPedidoProcessamento = idPedidoProcessamento; }

    public String getCodigoautorizacao() { return codigoautorizacao; }
    public void setCodigoautorizacao(String codigoautorizacao) { this.codigoautorizacao = codigoautorizacao; }

    public Hub getCadHub() { return cadHub; }
    public void setCadHub(Hub cadHub) { this.cadHub = cadHub; }

    public String getChave() { return chave; }
    public void setChave(String chave) { this.chave = chave; }
}
