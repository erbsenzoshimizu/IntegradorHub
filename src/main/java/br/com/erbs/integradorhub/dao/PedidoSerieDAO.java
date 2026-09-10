package br.com.erbs.integradorhub.dao;

import br.com.erbs.integradorhub.bean.Pedido;
import br.com.erbs.integradorhub.bean.PedidoItens;
import br.com.erbs.integradorhub.bean.PedidoSerie;
import br.com.erbs.integradorhub.conexao.OracleConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PedidoSerieDAO {

    private static final Logger logger = LoggerFactory.getLogger(PedidoSerieDAO.class);

    private String retornarSql() {
        return "  SELECT pre.usu_codlan AS codigo,\n"
                + "       pre.usu_seqite AS sequenciaitem,\n"
                + "       pre.usu_numped AS pedido,\n"
                + "       pre.usu_seqlan AS sequencialancamento,\n"
                + "       pre.usu_codpro AS produto,\n"
                + "       pro.despro     AS produtodescricao,\n"
                + "       pre.usu_codder AS derivacao,\n"
                + "       pre.usu_numsep AS serie\n"
                + "  FROM USU_THUBPREI pre\n"
                + "  JOIN E075PRO pro\n"
                + "    ON pre.usu_codemp = pro.codemp\n"
                + "   AND pre.usu_codpro = pro.codpro\n"
                + " WHERE 0 = 0 "
                + "   AND (pre.usu_sitint = 'N' or pre.usu_sitint is null)\n"
                + "   AND pre.usu_numsep IS NOT NULL\n";
    }

    public List<PedidoSerie> getPedidoSeries(String pesquisaPor, String pesquisa) throws SQLException {
        List<PedidoSerie> resultado = new ArrayList<>();
        String sqlSelect = retornarSql();
        if (!pesquisa.equals("")) {
            sqlSelect += pesquisa;
        }
        logger.debug("SQL PedidoSerieDAO.getPedidoSeries: {}", sqlSelect);

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlSelect);
             ResultSet rs = pst.executeQuery()) {
            resultado = getListaPedidoSerie(rs);
        } catch (SQLException ex) {
            logger.error("Erro ao consultar séries: {}", ex.getMessage(), ex);
            throw ex;
        }
        return resultado;
    }

    private List<PedidoSerie> getListaPedidoSerie(ResultSet rs) throws SQLException {
        List<PedidoSerie> resultado = new ArrayList<>();
        while (rs.next()) {
            PedidoSerie e = new PedidoSerie();
            e.setCodigo(rs.getInt("codigo"));
            e.setDerivacao(rs.getString("derivacao"));
            e.setProduto(rs.getString("produto"));
            e.setProdutodescricao(rs.getString("produtodescricao"));
            e.setPedido(rs.getInt("pedido"));
            e.setSequenciaitem(rs.getInt("sequenciaitem"));
            e.setSequencialancamento(rs.getInt("sequencialancamento"));
            e.setSerie(rs.getString("serie"));
            resultado.add(e);
        }
        return resultado;
    }

    public boolean atualizarPre(Pedido pedido, List<PedidoItens> itens) throws SQLException {
        String sqlUpdate = "UPDATE usu_thubprei SET "
                + "  usu_nomcli=?, usu_numped=?, usu_seqite=? "
                + " WHERE usu_pedcod = ?"
                + " AND usu_codpro = ? "
                + " AND usu_codder = ? ";

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlUpdate)) {

            for (PedidoItens p : itens) {
                pst.setString(1, "CONSUMIDOR");
                pst.setInt(2, pedido.getPedido());
                pst.setInt(3, p.getSequenciaSapiens());
                pst.setInt(4, pedido.getCodigo());
                pst.setString(5, p.getProduto());
                pst.setString(6, p.getDerivacao());
                pst.executeUpdate();
            }
            return true;
        } catch (SQLException ex) {
            logger.error("Erro ao atualizar pré-nota do pedido {}: {}", pedido.getCodigo(), ex.getMessage(), ex);
            return false;
        }
    }
}
