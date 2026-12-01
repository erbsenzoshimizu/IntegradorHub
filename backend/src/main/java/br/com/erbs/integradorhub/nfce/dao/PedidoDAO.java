package br.com.erbs.integradorhub.nfce.dao;

import br.com.erbs.integradorhub.nfce.bean.Pedido;
import org.jdbi.v3.sqlobject.config.RegisterBeanMapper;
import org.jdbi.v3.sqlobject.customizer.BindBean;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;

import java.util.List;

/**
 * Repository de pedidos Hub (usu_thubped) via JDBI3 SQL Object.
 */
@RegisterBeanMapper(Pedido.class)
public interface PedidoDAO {

    String SQL_BASE = """
            SELECT usu_thubped.usu_codlan    AS codigo,
                   usu_thubped.usu_codemp    AS empresa,
                   usu_thubped.usu_codfil    AS filial,
                   usu_thubped.usu_numped    AS pedido,
                   usu_thubped.usu_codcli    AS cliente,
                   usu_thubped.usu_datemi    AS emissao,
                   usu_thubped.usu_numnfv    AS nota,
                   usu_thubped.usu_codhub    AS hubcodigo,
                   usu_thubped.usu_codven    AS vendedor,
                   usu_thubped.usu_codrep    AS representante,
                   usu_thubped.usu_codpre    AS codigoprevenda,
                   usu_thubped.usu_codtra    AS codigotransportadora,
                   usu_thubped.usu_vlrbru    AS valorbruto,
                   usu_thubped.usu_vlrliq    AS valorliquido,
                   usu_thubped.usu_codcpg    AS condicaopagamento,
                   usu_thubped.usu_codtpr    AS tabela,
                   usu_thubped.usu_logerp    AS logerp,
                   usu_thubped.usu_codfpg    AS formapagamento,
                   usu_thubped.usu_nsutef    AS codigoautorizacao,
                   usu_thubped.usu_cattef    AS "idPedidoProcessamento",
                   usu_thubped.usu_idtef     AS "idPedidoTef",
                   usu_thubped.usu_obsped    AS observacao,
                   usu_thubped.usu_staped    AS status,
                   usu_thubped.usu_chvdoe    AS chave,
                   usu_thub.usu_codfil       AS filialhub
              FROM usu_thubped
              LEFT JOIN usu_thub
                ON usu_thub.usu_codlan = usu_thubped.usu_codhub
             WHERE usu_thubped.usu_codemp > 0
            """;

    @SqlQuery(SQL_BASE + " AND usu_thubped.usu_tnspro IN ('905HB', '908HB') AND usu_thubped.usu_staped = 'TRANSMITIDO' ORDER BY usu_thubped.usu_codlan")
    List<Pedido> getPedidosTransmitidos();

    @SqlQuery(SQL_BASE + " AND usu_thubped.usu_tnspro IN ('905HB', '908HB') AND usu_thubped.usu_staped = 'FECHADO' AND usu_thubped.usu_numped > 0 AND (usu_thubped.usu_numnfv IS NULL OR usu_thubped.usu_numnfv = 0) AND EXISTS (SELECT 1 FROM e120ped WHERE e120ped.codemp = usu_thubped.usu_codemp AND e120ped.codfil = usu_thub.usu_codfil AND e120ped.numped = usu_thubped.usu_numped AND e120ped.sitped IN (1, 2)) ORDER BY usu_thubped.usu_codlan")
    List<Pedido> getPedidosFechadosSemNota();

    @SqlQuery(SQL_BASE + " AND usu_thubped.usu_tnspro IN ('905HB', '908HB') AND usu_thubped.usu_staped = 'FECHADO' AND usu_thubped.usu_numnfv > 0 AND (usu_thubped.usu_chvdoe IS NULL OR usu_thubped.usu_chvdoe = '') ORDER BY usu_thubped.usu_codlan")
    List<Pedido> getPedidosFechadosSemChave();

    @SqlUpdate("UPDATE usu_thubped SET usu_staped = :status, usu_logerp = :logerp, usu_numped = :pedido, usu_numnfv = :nota, usu_chvdoe = :chave WHERE usu_codlan = :codigo")
    int atualizarPedido(@BindBean Pedido pedido);

    @SqlUpdate("UPDATE usu_thubped SET usu_staped = 'ENVIADO', usu_logerp = :logerp WHERE usu_codlan = :codigo AND usu_staped = 'TRANSMITIDO'")
    int reservarPedido(@BindBean Pedido pedido);

    @SqlUpdate("UPDATE usu_thubped SET usu_logerp = :logerp WHERE usu_codlan = :codigo AND usu_staped = 'FECHADO' AND usu_numped > 0 AND (usu_numnfv IS NULL OR usu_numnfv = 0) AND (usu_logerp IS NULL OR usu_logerp NOT LIKE 'Emitindo%')")
    int reservarNota(@BindBean Pedido pedido);
}
