package br.com.erbs.integradorhub.dao;

import br.com.erbs.integradorhub.bean.Pedido;
import br.com.erbs.integradorhub.conexao.OracleConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PedidoDAO {

    private static final Logger logger = LoggerFactory.getLogger(PedidoDAO.class);

    private String retornarSql() {
        return "select usu_thubped.usu_codlan codigo,\n"
                + "       usu_thubped.usu_codemp empresa,\n"
                + "       usu_thubped.usu_codfil filial,\n"
                + "       usu_thubped.usu_numped pedido,\n"
                + "       usu_thubped.usu_codcli cliente,\n"
                + "       usu_thubped.usu_datemi emissao,\n"
                + "       usu_thubped.usu_numnfv nota,\n"
                + "       usu_thubped.usu_codhub hubcodigo,\n"
                + "       usu_thubped.usu_codven vendedor,\n"
                + "       usu_thubped.usu_codrep representante,\n"
                + "       usu_thubped.usu_codpre codigoprevenda,\n"
                + "       usu_thubped.usu_codtra codigotransportadora,\n"
                + "       usu_thubped.usu_vlrbru valorbruto,\n"
                + "       usu_thubped.usu_vlrliq valorliquido,\n"
                + "       usu_thubped.usu_codcpg condicaopagamento,\n"
                + "       usu_thubped.usu_codtpr tabela,\n"
                + "       usu_thubped.usu_logerp logerp,\n"
                + "       usu_thubped.usu_codfpg formapagamento,\n"
                + "       usu_thubped.usu_nsutef codigoautorizacao,\n"
                + "       usu_thubped.usu_cattef idPedidoProcessamento,\n"
                + "       usu_thubped.usu_idtef  idPedidoTef,\n"
                + "       usu_thubped.usu_obsped observacao,\n"
                + "       usu_thubped.usu_staped status,\n"
                + "       usu_thubped.usu_chvdoe chave,\n"
                + "       usu_thub.usu_codfil filiahub\n"
                + "  from usu_thubped\n"
                + "  left join usu_thub\n"
                + "    on usu_thub.usu_codlan = usu_thubped.usu_codhub\n"
                + " where usu_codemp > 0\n"
                + "   \n";
    }

    public List<Pedido> getPedidos(String pesquisaPor, String pesquisa) throws SQLException {
        List<Pedido> resultado = new ArrayList<>();
        String sqlSelect = retornarSql();
        if (!pesquisa.equals("")) {
            sqlSelect += pesquisa;
        }
        logger.debug("SQL PedidoDAO.getPedidos: {}", sqlSelect);

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlSelect);
             ResultSet rs = pst.executeQuery()) {
            resultado = getListaPedido(rs);
        } catch (SQLException ex) {
            logger.error("Erro ao consultar pedidos: {}", ex.getMessage(), ex);
            throw ex;
        }
        return resultado;
    }

    public Pedido getPedido(String pesquisaPor, String pesquisa) throws SQLException {
        String sqlSelect = retornarSql();
        if (!pesquisa.equals("")) {
            sqlSelect += pesquisa;
        }
        logger.debug("SQL PedidoDAO.getPedido: {}", sqlSelect);

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlSelect);
             ResultSet rs = pst.executeQuery()) {
            List<Pedido> resultado = getListaPedido(rs);
            if (!resultado.isEmpty()) {
                return resultado.get(0);
            }
        } catch (SQLException ex) {
            logger.error("Erro ao consultar pedido: {}", ex.getMessage(), ex);
            throw ex;
        }
        return null;
    }

    private List<Pedido> getListaPedido(ResultSet rs) throws SQLException {
        List<Pedido> resultado = new ArrayList<>();
        while (rs.next()) {
            Pedido e = new Pedido();
            e.setCodigo(rs.getInt("codigo"));
            e.setCliente(rs.getInt("cliente"));
            e.setVendedor(rs.getInt("vendedor"));
            e.setCodigoprevenda(0);
            e.setCodigotransportadora(rs.getInt("codigotransportadora"));
            e.setCondicaopagamento(rs.getString("condicaopagamento"));
            e.setEmissao(rs.getDate("emissao"));
            e.setEmpresa(rs.getInt("empresa"));
            e.setFilial(rs.getInt("filial"));
            e.setFilialhub(rs.getInt("filiahub"));
            e.setFormapagamento(rs.getString("formapagamento"));
            e.setHubcodigo(rs.getInt("hubcodigo"));
            e.setObservacao(rs.getString("observacao"));
            e.setPedido(rs.getInt("pedido"));
            e.setRepresentante(rs.getInt("representante"));
            e.setTabela(rs.getString("tabela"));
            e.setValorbruto(rs.getDouble("valorbruto"));
            e.setValorliquido(rs.getDouble("valorliquido"));
            e.setLogerp(rs.getString("logerp"));
            e.setNota(rs.getInt("nota"));
            e.setStatus(rs.getString("status"));
            e.setCodigoautorizacao(rs.getString("codigoautorizacao"));
            e.setIdPedidoTef(rs.getString("idPedidoTef"));
            e.setIdPedidoProcessamento(rs.getString("idPedidoProcessamento"));
            e.setChave(rs.getString("chave"));
            resultado.add(e);
        }
        return resultado;
    }

    public boolean atualizarPedido(Pedido pedido) throws SQLException {
        String sqlUpdate = "UPDATE usu_thubped SET usu_staped=?, usu_logerp=?, usu_numped=?, usu_numnfv=?, usu_chvdoe=?"
                + " WHERE usu_codlan = ?";

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlUpdate)) {
            pst.setString(1, pedido.getStatus());
            pst.setString(2, pedido.getLogerp());
            pst.setInt(3, pedido.getPedido());
            pst.setInt(4, pedido.getNota());
            pst.setString(5, pedido.getChave());
            pst.setInt(6, pedido.getCodigo());
            pst.executeUpdate();
            return true;
        } catch (SQLException ex) {
            logger.error("Erro ao atualizar pedido {}: {}", pedido.getCodigo(), ex.getMessage(), ex);
            return false;
        }
    }
}
