package br.com.erbs.integradorhub.dao;

import br.com.erbs.integradorhub.bean.Pedido;
import br.com.erbs.integradorhub.conexao.OracleConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class PedidoErpDAO {

    private static final Logger logger = LoggerFactory.getLogger(PedidoErpDAO.class);

    public boolean atualizarPedido(Pedido pedido) throws SQLException {
        String sqlUpdate = "UPDATE e120ped SET"
                + "  usu_codhub=?, usu_diavct=?, usu_pedwebid=?, usu_libped=?, usu_libweb=?, "
                + "  usu_tippedhub=?, usu_stapedhub=?, usu_codhubven=?, usu_cattef=?, usu_nsutef=?,"
                + " usu_idtef=?, usu_fildes=? "
                + " WHERE codemp = ? AND codcli = ? AND numped = ?";

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlUpdate)) {

            pst.setInt(1, pedido.getHubcodigo());
            pst.setInt(2, pedido.getDiavencimento());
            pst.setInt(3, pedido.getCodigo());
            pst.setString(4, "G");
            pst.setString(5, "N");
            pst.setString(6, "PEDIDO");
            pst.setString(7, "G");
            pst.setInt(8, pedido.getVendedor());
            pst.setString(9, pedido.getIdPedidoProcessamento());
            pst.setString(10, pedido.getCodigoautorizacao());
            pst.setString(11, pedido.getIdPedidoTef());
            pst.setInt(12, pedido.getFilialhub());

            pst.setInt(13, pedido.getEmpresa());
            pst.setInt(14, pedido.getCliente());
            pst.setInt(15, pedido.getPedido());

            pst.executeUpdate();
            return true;
        } catch (SQLException ex) {
            logger.error("Erro ao atualizar pedido ERP {}: {}", pedido.getPedido(), ex.getMessage(), ex);
            return false;
        }
    }
}
