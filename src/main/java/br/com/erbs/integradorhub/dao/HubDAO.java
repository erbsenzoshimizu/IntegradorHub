package br.com.erbs.integradorhub.dao;

import br.com.erbs.integradorhub.bean.Hub;
import br.com.erbs.integradorhub.conexao.OracleConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class HubDAO {

    private static final Logger logger = LoggerFactory.getLogger(HubDAO.class);

    private String retornarSql() {
        return "select usu_codlan codigo,\n"
                + "          usu_codapp codigoapp,\n"
                + "          usu_nomhub nome,\n"
                + "          usu_esthub estado,\n"
                + "          usu_codrep representante,\n"
                + "          usu_codcli cliente,\n"
                + "          usu_codgar garantia,\n"
                + "          usu_coddep deposito,\n"
                + "          usu_icmneg icmsnegociado,\n"
                + "          usu_istneg istnegociado,\n"
                + "          usu_depgar depositogarantia,\n"
                + "          usu_codtpr tabela,\n"
                + "          usu_tnspro transacao,\n"
                + "          usu_tnsgar transacaogarantia,\n"
                + "          usu_clivin clientehub,\n"
                + "          usu_codfil filial,\n"
                + "          usu_empnfv empresa,\n"
                + "          '.' as derivacao,\n"
                + "          'ATIVO' situacao,\n"
                + "          usu_tnsnfc transacaopedidonfce,\n"
                + "          usu_tnsnfcnf transacaonfce\n"
                + "     from usu_thub hub\n"
                + "     where 0 = 0 \n";
    }

    public List<Hub> getHubs(String pesquisaPor, String pesquisa) throws SQLException {
        List<Hub> resultado = new ArrayList<>();
        String sqlSelect = retornarSql();
        if (!pesquisa.equals("")) {
            sqlSelect += pesquisa;
        }
        logger.debug("SQL HubDAO.getHubs: {}", sqlSelect);

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlSelect);
             ResultSet rs = pst.executeQuery()) {
            resultado = getListaHub(rs);
        } catch (SQLException ex) {
            logger.error("Erro ao consultar hubs: {}", ex.getMessage(), ex);
            throw ex;
        }
        return resultado;
    }

    public Hub getHub(String pesquisaPor, String pesquisa) throws SQLException {
        String sqlSelect = retornarSql();
        if (!pesquisa.equals("")) {
            sqlSelect += pesquisa;
        }
        logger.debug("SQL HubDAO.getHub: {}", sqlSelect);

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlSelect);
             ResultSet rs = pst.executeQuery()) {
            List<Hub> resultado = getListaHub(rs);
            if (!resultado.isEmpty()) {
                return resultado.get(0);
            }
        } catch (SQLException ex) {
            logger.error("Erro ao consultar hub: {}", ex.getMessage(), ex);
            throw ex;
        }
        return null;
    }

    private List<Hub> getListaHub(ResultSet rs) throws SQLException {
        List<Hub> resultado = new ArrayList<>();
        while (rs.next()) {
            Hub e = new Hub();
            e.setCodigo(rs.getInt("codigo"));
            e.setCodigoapp(rs.getInt("codigoapp"));
            e.setCliente(rs.getInt("cliente"));
            e.setClientehub(rs.getInt("clientehub"));
            e.setDeposito(rs.getString("deposito"));
            e.setDerivacao(rs.getString("derivacao"));
            e.setEstado(rs.getString("estado"));
            e.setFilial(rs.getInt("filial"));
            e.setEmpresa(rs.getInt("empresa"));
            e.setGarantia(rs.getInt("garantia"));
            e.setGrupocliente(e.getGarantia());
            e.setNome(rs.getString("nome"));
            e.setRepresentante(rs.getInt("representante"));
            e.setTabela(rs.getString("tabela"));
            e.setSituacao(rs.getString("situacao"));
            e.setTransacao(rs.getString("transacao"));
            e.setDepositogarantia(rs.getString("depositogarantia"));
            e.setTransacaogarantia(rs.getString("transacaogarantia"));
            e.setIstnegociado(rs.getDouble("istnegociado"));
            e.setIcmsnegociado(rs.getDouble("icmsnegociado"));
            e.setTransacaoPedidoNFCe(rs.getString("transacaopedidonfce"));
            e.setTransacaoNFCe(rs.getString("transacaonfce"));
            resultado.add(e);
        }
        return resultado;
    }
}
