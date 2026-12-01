package br.com.erbs.integradorhub.nfce.dao;

import br.com.erbs.integradorhub.nfce.bean.PedidoItens;
import org.jdbi.v3.sqlobject.config.RegisterBeanMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.customizer.BindBean;
import org.jdbi.v3.sqlobject.statement.SqlBatch;
import org.jdbi.v3.sqlobject.statement.SqlQuery;

import java.util.List;

/**
 * Repository de itens de pedido Hub (usu_thubpedi) via JDBI3 SQL Object.
 */
@RegisterBeanMapper(PedidoItens.class)
public interface PedidoItensDAO {

    @SqlQuery("""
            SELECT usu_codemp AS empresa,
                   usu_codlan AS codigo,
                   usu_seqlan AS sequencia,
                   usu_codpro AS produto,
                   usu_codder AS derivacao,
                   usu_qtdped AS quantidade,
                   usu_preuni AS precounitariooriginal,
                   CASE WHEN usu_pertax > 0 THEN usu_taxacr ELSE usu_preuni END AS precounitario,
                   usu_preven AS precovendaoriginal,
                   CASE WHEN usu_pertax > 0 THEN usu_taxacr ELSE usu_preven END AS precovenda,
                   usu_pertax AS taxaper,
                   usu_taxacr AS taxavalor,
                   usu_vlrtot AS valortotal,
                   usu_seqipd AS sequenciaSapiens
              FROM usu_thubpedi
             WHERE usu_codemp = :empresa
               AND usu_codlan = :codigo
             ORDER BY usu_seqlan
            """)
    List<PedidoItens> getItensByPedido(@Bind("empresa") int empresa, @Bind("codigo") int codigo);

    @SqlBatch("UPDATE usu_thubpedi SET usu_numped = :numped, usu_seqipd = :item.sequenciaSapiens WHERE usu_codlan = :codlan AND usu_seqlan = :item.sequencia")
    void atualizarItens(@Bind("numped") int numped,
                        @Bind("codlan") int codlan,
                        @BindBean("item") List<PedidoItens> itens);
}
