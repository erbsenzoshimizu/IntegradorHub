package br.com.erbs.integradorhub.manutencao;

/**
 * Manutencao com criticidade PR0 (e103emt/e900cop) para escalonamento
 * de alertas em grupos WhatsApp.
 *
 * <p>O campo {@code stausu} (e103emt.usu_stausu) funciona como contador de
 * escalonamento: incrementado a cada ciclo, define o nivel do grupo
 * (1-3 N1, 4-6 Gestao, 7-9 Direcao, 10 encerra).</p>
 */
public class ManutencaoPr0 {

    private Integer codemp = 0;
    private String codori;
    private Integer numorp = 0;
    private Integer nummnt = 0;
    private String codeqp;
    private String deseqp;
    private String desmnt;
    private String codpro;
    private String despro;
    private String codpri;
    private Integer usuger = 0;
    private String nomusu;
    private String stausu;

    public Integer getCodemp() {
        return codemp;
    }

    public void setCodemp(Integer codemp) {
        this.codemp = codemp;
    }

    public String getCodori() {
        return codori;
    }

    public void setCodori(String codori) {
        this.codori = codori;
    }

    public Integer getNumorp() {
        return numorp;
    }

    public void setNumorp(Integer numorp) {
        this.numorp = numorp;
    }

    public Integer getNummnt() {
        return nummnt;
    }

    public void setNummnt(Integer nummnt) {
        this.nummnt = nummnt;
    }

    public String getCodeqp() {
        return codeqp;
    }

    public void setCodeqp(String codeqp) {
        this.codeqp = codeqp;
    }

    public String getDeseqp() {
        return deseqp;
    }

    public void setDeseqp(String deseqp) {
        this.deseqp = deseqp;
    }

    public String getDesmnt() {
        return desmnt;
    }

    public void setDesmnt(String desmnt) {
        this.desmnt = desmnt;
    }

    public String getCodpro() {
        return codpro;
    }

    public void setCodpro(String codpro) {
        this.codpro = codpro;
    }

    public String getDespro() {
        return despro;
    }

    public void setDespro(String despro) {
        this.despro = despro;
    }

    public String getCodpri() {
        return codpri;
    }

    public void setCodpri(String codpri) {
        this.codpri = codpri;
    }

    public Integer getUsuger() {
        return usuger;
    }

    public void setUsuger(Integer usuger) {
        this.usuger = usuger;
    }

    public String getNomusu() {
        return nomusu;
    }

    public void setNomusu(String nomusu) {
        this.nomusu = nomusu;
    }

    public String getStausu() {
        return stausu;
    }

    public void setStausu(String stausu) {
        this.stausu = stausu;
    }
}
