package br.com.erbs.integradorhub.nfce.dao;

import br.com.erbs.integradorhub.nfce.bean.PedidoItens;
import br.com.erbs.integradorhub.nfce.bean.PedidoSerie;
import org.jdbi.v3.sqlobject.config.RegisterBeanMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.customizer.BindBean;
import org.jdbi.v3.sqlobject.statement.SqlBatch;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;

import java.util.List;

/**
 * Repository de séries de pré-nota (usu_thubprei) via JDBI3 SQL Object.
 */
@RegisterBeanMapper(PedidoSerie.class)
public interface PedidoSerieDAO {

    @SqlQuery("""
            SELECT pre.usu_codlan AS codigo,
                   pre.usu_seqite AS sequenciaitem,
                   pre.usu_numped AS pedido,
                   pre.usu_seqlan AS sequencialancamento,
                   pre.usu_codpro AS produto,
                   pro.despro     AS produtodescricao,
                   pre.usu_codder AS derivacao,
                   pre.usu_numsep AS serie
              FROM USU_THUBPREI pre
              JOIN E075PRO pro
                ON pre.usu_codemp = pro.codemp
               AND pre.usu_codpro = pro.codpro
             WHERE (pre.usu_sitint = 'N' OR pre.usu_sitint IS NULL)
               AND pre.usu_numsep IS NOT NULL
               AND pre.usu_pedcod = :pedidoCodigo
             ORDER BY pre.usu_codlan, pre.usu_seqite
            """)
    List<PedidoSerie> getSeriesByPedidoCodigo(@Bind("pedidoCodigo") int pedidoCodigo);

    @SqlUpdate("UPDATE usu_thubprei SET usu_nomcli = 'CONSUMIDOR', usu_numped = :pedido, usu_seqite = :item.sequenciaSapiens WHERE usu_pedcod = :pedidoCodigo AND usu_codpro = :item.produto AND usu_codder = :item.derivacao")
    int atualizarPre(@Bind("pedido") int numeroPedido,
                     @Bind("pedidoCodigo") int pedidoCodigo,
                     @BindBean("item") PedidoItens item);

    @SqlBatch("UPDATE usu_thubprei SET usu_nomcli = 'CONSUMIDOR', usu_numped = :pedido, usu_seqite = :item.sequenciaSapiens WHERE usu_pedcod = :pedidoCodigo AND usu_codpro = :item.produto AND usu_codder = :item.derivacao")
    void atualizarPreBatch(@Bind("pedido") int numeroPedido,
                           @Bind("pedidoCodigo") int pedidoCodigo,
                           @BindBean("item") List<PedidoItens> itens);
}
