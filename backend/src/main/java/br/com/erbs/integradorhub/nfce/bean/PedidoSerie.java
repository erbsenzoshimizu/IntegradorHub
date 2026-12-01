package br.com.erbs.integradorhub.nfce.bean;

public class PedidoSerie {

    private Integer codigo;
    private Integer sequenciaitem;
    private Integer pedido;
    private Integer sequencialancamento;
    private String produto;
    private String produtodescricao;
    private String derivacao;
    private String serie;

    public Integer getCodigo() { return codigo; }
    public void setCodigo(Integer codigo) { this.codigo = codigo; }

    public Integer getSequenciaitem() { return sequenciaitem; }
    public void setSequenciaitem(Integer sequenciaitem) { this.sequenciaitem = sequenciaitem; }

    public Integer getPedido() { return pedido; }
    public void setPedido(Integer pedido) { this.pedido = pedido; }

    public Integer getSequencialancamento() { return sequencialancamento; }
    public void setSequencialancamento(Integer sequencialancamento) { this.sequencialancamento = sequencialancamento; }

    public String getProduto() { return produto; }
    public void setProduto(String produto) { this.produto = produto; }

    public String getProdutodescricao() { return produtodescricao; }
    public void setProdutodescricao(String produtodescricao) { this.produtodescricao = produtodescricao; }

    public String getDerivacao() { return derivacao; }
    public void setDerivacao(String derivacao) { this.derivacao = derivacao; }

    public String getSerie() { return serie; }
    public void setSerie(String serie) { this.serie = serie; }
}
