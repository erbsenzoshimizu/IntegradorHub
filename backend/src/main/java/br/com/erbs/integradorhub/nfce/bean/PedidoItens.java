package br.com.erbs.integradorhub.nfce.bean;

public class PedidoItens {

    private Integer empresa = 0;
    private Integer codigo = 0;
    private Integer sequencia = 0;
    private Integer sequenciaSapiens = 0;
    private String produto;
    private String derivacao;
    private double quantidade = 0;
    private double precounitariooriginal = 0;
    private double precounitario = 0;
    private double precovenda = 0;
    private double precovendaoriginal = 0;
    private double taxaper = 0;
    private double taxavalor = 0;
    private double valortotal = 0;

    public Integer getEmpresa() { return empresa; }
    public void setEmpresa(Integer empresa) { this.empresa = empresa; }

    public Integer getCodigo() { return codigo; }
    public void setCodigo(Integer codigo) { this.codigo = codigo; }

    public Integer getSequencia() { return sequencia; }
    public void setSequencia(Integer sequencia) { this.sequencia = sequencia; }

    public String getProduto() { return produto; }
    public void setProduto(String produto) { this.produto = produto; }

    public String getDerivacao() { return derivacao; }
    public void setDerivacao(String derivacao) { this.derivacao = derivacao; }

    public double getQuantidade() { return quantidade; }
    public void setQuantidade(double quantidade) { this.quantidade = quantidade; }

    public double getPrecounitariooriginal() { return precounitariooriginal; }
    public void setPrecounitariooriginal(double precounitariooriginal) { this.precounitariooriginal = precounitariooriginal; }

    public double getPrecounitario() { return precounitario; }
    public void setPrecounitario(double precounitario) { this.precounitario = precounitario; }

    public double getPrecovenda() { return precovenda; }
    public void setPrecovenda(double precovenda) { this.precovenda = precovenda; }

    public double getPrecovendaoriginal() { return precovendaoriginal; }
    public void setPrecovendaoriginal(double precovendaoriginal) { this.precovendaoriginal = precovendaoriginal; }

    public double getTaxaper() { return taxaper; }
    public void setTaxaper(double taxaper) { this.taxaper = taxaper; }

    public double getTaxavalor() { return taxavalor; }
    public void setTaxavalor(double taxavalor) { this.taxavalor = taxavalor; }

    public double getValortotal() { return valortotal; }
    public void setValortotal(double valortotal) { this.valortotal = valortotal; }

    public Integer getSequenciaSapiens() { return sequenciaSapiens; }
    public void setSequenciaSapiens(Integer sequenciaSapiens) { this.sequenciaSapiens = sequenciaSapiens; }
}
