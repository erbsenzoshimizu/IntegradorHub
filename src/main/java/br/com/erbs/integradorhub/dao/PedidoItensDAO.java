package br.com.erbs.integradorhub.dao;

import br.com.erbs.integradorhub.bean.Pedido;
import br.com.erbs.integradorhub.bean.PedidoItens;
import br.com.erbs.integradorhub.conexao.OracleConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PedidoItensDAO {

    private static final Logger logger = LoggerFactory.getLogger(PedidoItensDAO.class);

    private String retornarSql() {
        return "  select usu_codemp empresa,\n"
                + "        usu_codlan codigo,\n"
                + "        usu_seqlan sequencia,\n"
                + "        usu_codpro produto,\n"
                + "        usu_codder derivacao,\n"
                + "        usu_qtdped quantidade,\n"
                + "        usu_preuni precounitariooriginal,\n"
                + "        case\n"
                + "          when usu_pertax > 0 then\n"
                + "           usu_taxacr\n"
                + "          else\n"
                + "           usu_preuni\n"
                + "        end as precounitario,\n"
                + "        usu_preven precovendaoriginal,\n"
                + "        case\n"
                + "          when usu_pertax > 0 then\n"
                + "           usu_taxacr\n"
                + "          else\n"
                + "           usu_preven\n"
                + "        end as precovenda,\n"
                + "        usu_pertax taxaper,\n"
                + "        usu_taxacr taxavalor,\n"
                + "        usu_vlrtot valortotal\n"
                + "   from usu_thubpedi\n"
                + "  where 0 = 0\n";
    }

    public List<PedidoItens> getPedidoItens(String pesquisaPor, String pesquisa) throws SQLException {
        List<PedidoItens> resultado = new ArrayList<>();
        String sqlSelect = retornarSql();
        if (!pesquisa.equals("")) {
            sqlSelect += pesquisa;
        }
        logger.debug("SQL PedidoItensDAO.getPedidoItens: {}", sqlSelect);

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlSelect);
             ResultSet rs = pst.executeQuery()) {
            resultado = getListaPedidoItens(rs);
        } catch (SQLException ex) {
            logger.error("Erro ao consultar itens do pedido: {}", ex.getMessage(), ex);
            throw ex;
        }
        return resultado;
    }

    private List<PedidoItens> getListaPedidoItens(ResultSet rs) throws SQLException {
        List<PedidoItens> resultado = new ArrayList<>();
        int seqipd = 0;
        while (rs.next()) {
            seqipd++;
            PedidoItens e = new PedidoItens();
            e.setCodigo(rs.getInt("codigo"));
            e.setDerivacao(rs.getString("derivacao"));
            e.setEmpresa(rs.getInt("empresa"));
            e.setPrecounitario(rs.getDouble("precounitario"));
            e.setPrecounitariooriginal(rs.getDouble("precounitariooriginal"));
            e.setPrecovenda(rs.getDouble("precovenda"));
            e.setPrecovendaoriginal(rs.getDouble("precovendaoriginal"));
            e.setTaxaper(rs.getDouble("taxaper"));
            e.setTaxavalor(rs.getDouble("taxavalor"));
            e.setValortotal(rs.getDouble("valortotal"));
            e.setProduto(rs.getString("produto"));
            e.setQuantidade(rs.getDouble("quantidade"));
            e.setSequencia(rs.getInt("sequencia"));
            e.setSequenciaSapiens(seqipd);
            resultado.add(e);
        }
        return resultado;
    }

    public boolean atualizarPedido(Pedido pedido, List<PedidoItens> itens) throws SQLException {
        String sqlUpdate = "UPDATE usu_thubpedi SET usu_numped=?, usu_seqipd=?"
                + " WHERE usu_codlan = ? AND usu_seqlan = ?";

        if (pedido.getPedido() <= 0) {
            return false;
        }

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlUpdate)) {
            for (PedidoItens ite : itens) {
                pst.setInt(1, pedido.getPedido());
                pst.setInt(2, ite.getSequenciaSapiens());
                pst.setInt(3, pedido.getCodigo());
                pst.setInt(4, ite.getSequencia());
                pst.executeUpdate();
            }
            return true;
        } catch (SQLException ex) {
            logger.error("Erro ao atualizar itens do pedido {}: {}", pedido.getCodigo(), ex.getMessage(), ex);
            return false;
        }
    }
}
