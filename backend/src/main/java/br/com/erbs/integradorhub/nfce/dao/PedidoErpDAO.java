package br.com.erbs.integradorhub.nfce.dao;

import br.com.erbs.integradorhub.nfce.bean.Pedido;
import org.jdbi.v3.sqlobject.customizer.BindBean;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;

/**
 * Repository de pedidos no Sapiens (e120ped) via JDBI3 SQL Object.
 *
 * <p>Atualiza campos auxiliares do pedido ERP após gravação no Sapiens,
 * vinculando o pedido Sapiens ao pedido Hub.</p>
 */
public interface PedidoErpDAO {

    @SqlUpdate("""
            UPDATE e120ped SET
                   usu_codhub     = :hubcodigo,
                   usu_diavct     = :diavencimento,
                   usu_pedwebid   = :codigo,
                   usu_libped     = 'G',
                   usu_libweb     = 'N',
                   usu_tippedhub  = 'PEDIDO',
                   usu_stapedhub  = 'G',
                   usu_codhubven  = :vendedor,
                   usu_cattef     = :idPedidoProcessamento,
                   usu_nsutef     = :codigoautorizacao,
                   usu_idtef      = :idPedidoTef,
                   usu_fildes     = :filialhub
             WHERE codemp = :empresa
               AND codcli = :cliente
               AND numped = :pedido
            """)
    int atualizarPedido(@BindBean Pedido pedido);
}
