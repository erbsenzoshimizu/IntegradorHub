package br.com.erbs.integradorhub.nfce.bean;

public class Hub {

    private Integer codigo = 0;
    private Integer codigoapp = 0;
    private Integer cliente = 0;
    private Integer clientehub = 0;
    private Integer filial = 0;
    private Integer empresa = 0;
    private Integer garantia = 0;
    private Integer grupocliente = 0;

    private double icmsnegociado = 0;
    private double istnegociado = 0;

    private Integer representante = 0;
    private String derivacao = "0";
    private String nome;
    private String estado;
    private String deposito = "";
    private String depositogarantia = "";
    private String transacao = "";
    private String transacaogarantia = "";
    private String tabela = "";
    private String situacao = "ATIVO";
    private String transacaoPedidoNFCe;
    private String transacaoNFCe;

    public Hub() {
    }

    public Hub(int codigo, int cliente, int clientehub, String nome,
               String transacao, String deposito, String derivacao) {
        this.codigo = codigo;
        this.cliente = cliente;
        this.clientehub = clientehub;
        this.nome = nome;
        this.transacao = transacao;
        this.deposito = deposito;
        this.derivacao = derivacao;
    }

    public Integer getCodigo() { return codigo; }
    public void setCodigo(Integer codigo) { this.codigo = codigo; }

    public Integer getCodigoapp() { return codigoapp; }
    public void setCodigoapp(Integer codigoapp) { this.codigoapp = codigoapp; }

    public Integer getCliente() { return cliente; }
    public void setCliente(Integer cliente) { this.cliente = cliente; }

    public Integer getClientehub() { return clientehub; }
    public void setClientehub(Integer clientehub) { this.clientehub = clientehub; }

    public Integer getFilial() { return filial; }
    public void setFilial(Integer filial) { this.filial = filial; }

    public Integer getGarantia() { return garantia; }
    public void setGarantia(Integer garantia) { this.garantia = garantia; }

    public Integer getRepresentante() { return representante; }
    public void setRepresentante(Integer representante) { this.representante = representante; }

    public String getDerivacao() { return derivacao; }
    public void setDerivacao(String derivacao) { this.derivacao = derivacao; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getSituacao() { return situacao; }
    public void setSituacao(String situacao) { this.situacao = situacao; }

    public String getDeposito() { return deposito; }
    public void setDeposito(String deposito) { this.deposito = deposito; }

    public String getTransacao() { return transacao; }
    public void setTransacao(String transacao) { this.transacao = transacao; }

    public String getTabela() { return tabela; }
    public void setTabela(String tabela) { this.tabela = tabela; }

    public Integer getEmpresa() { return empresa; }
    public void setEmpresa(Integer empresa) { this.empresa = empresa; }

    public Integer getGrupocliente() { return grupocliente; }
    public void setGrupocliente(Integer grupocliente) { this.grupocliente = grupocliente; }

    public String getDepositogarantia() { return depositogarantia; }
    public void setDepositogarantia(String depositogarantia) { this.depositogarantia = depositogarantia; }

    public String getTransacaogarantia() { return transacaogarantia; }
    public void setTransacaogarantia(String transacaogarantia) { this.transacaogarantia = transacaogarantia; }

    public double getIcmsnegociado() { return icmsnegociado; }
    public void setIcmsnegociado(double icmsnegociado) { this.icmsnegociado = icmsnegociado; }

    public double getIstnegociado() { return istnegociado; }
    public void setIstnegociado(double istnegociado) { this.istnegociado = istnegociado; }

    public String getTransacaoPedidoNFCe() { return transacaoPedidoNFCe; }
    public void setTransacaoPedidoNFCe(String transacaoPedidoNFCe) { this.transacaoPedidoNFCe = transacaoPedidoNFCe; }

    public String getTransacaoNFCe() { return transacaoNFCe; }
    public void setTransacaoNFCe(String transacaoNFCe) { this.transacaoNFCe = transacaoNFCe; }
}
