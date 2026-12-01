package br.com.erbs.integradorhub.nfce.dao;

import br.com.erbs.integradorhub.nfce.bean.Hub;
import org.jdbi.v3.sqlobject.config.RegisterBeanMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlQuery;

/**
 * Repository de configuração Hub (usu_thub) via JDBI3 SQL Object.
 */
@RegisterBeanMapper(Hub.class)
public interface HubDAO {

    @SqlQuery("""
            SELECT usu_codlan    AS codigo,
                   usu_codapp    AS codigoapp,
                   usu_nomhub    AS nome,
                   usu_esthub    AS estado,
                   usu_codrep    AS representante,
                   usu_codcli    AS cliente,
                   usu_codgar    AS garantia,
                   usu_coddep    AS deposito,
                   usu_icmneg    AS icmsnegociado,
                   usu_istneg    AS istnegociado,
                   usu_depgar    AS depositogarantia,
                   usu_codtpr    AS tabela,
                   usu_tnspro    AS transacao,
                   usu_tnsgar    AS transacaogarantia,
                   usu_clivin    AS clientehub,
                   usu_codfil    AS filial,
                   usu_empnfv    AS empresa,
                   '.'           AS derivacao,
                   'ATIVO'       AS situacao,
                   usu_tnsnfc    AS transacaoPedidoNFCe,
                   usu_tnsnfcnf  AS transacaoNFCe
              FROM usu_thub
             WHERE usu_codlan = :hubcodigo
            """)
    Hub getHubByCodigo(@Bind("hubcodigo") int hubcodigo);
}
