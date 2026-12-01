package br.com.erbs.integradorhub.dao;

import br.com.erbs.integradorhub.bean.ManutencaoPr0;
import org.jdbi.v3.sqlobject.config.RegisterBeanMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;

import java.util.List;

/**
 * Repository de manutencoes PR0 (e103emt/e900cop) via JDBI3 SQL Object.
 *
 * <p>SQL portado verbatim de {@code ManutencaoDAO.retornarSql} do sistema ErbsNfce
 * (clausulas FROM/WHERE), com o filtro {@code codpri = 'PR0'} que o form aplicava
 * como parametro. A lista de colunas foi reduzida apenas aos campos utilizados
 * (aliases para o bean), sem alterar joins ou filtros.</p>
 */
@RegisterBeanMapper(ManutencaoPr0.class)
public interface ManutencaoPr0DAO {

    @SqlQuery("""
            SELECT E900COP.CODEMP AS codemp,
                   E900COP.CODORI AS codori,
                   E900COP.NUMORP AS numorp,
                   E900COP.NUMMNT AS nummnt,
                   E900COP.CODEQP AS codeqp,
                   E103EQP.DESEQP AS deseqp,
                   UPPER(E103EMT.DESMNT) AS desmnt,
                   E900COP.CODPRO AS codpro,
                   E075PRO.DESPRO AS despro,
                   E103EMT.CODPRI AS codpri,
                   E103EMT.USU_STAUSU AS stausu,
                   E900COP.USUGER AS usuger,
                   R999USU.NOMUSU AS nomusu
              FROM (((((((E900COP E900COP LEFT OUTER JOIN E075PRO E075PRO ON
                    E075PRO.CODEMP = E900COP.CODEMP AND
                    E075PRO.CODPRO = E900COP.CODPRO) LEFT OUTER JOIN E906OPE
                    E906OPE ON E906OPE.CODEMP = E900COP.CODEMP AND
                    E906OPE.NUMCAD = E900COP.USU_NUMCAD) LEFT OUTER JOIN E103EMT
                    E103EMT ON E103EMT.CODEMP = E900COP.CODEMP AND
                    E103EMT.CODEQP = E900COP.CODEQP AND
                    E103EMT.NUMMNT = E900COP.NUMMNT) LEFT OUTER JOIN E906OPE E906OPE ON
                    E906OPE.CODEMP = E900COP.CODEMP AND
                    E906OPE.NUMCAD = E900COP.USU_NUMCAD2) LEFT OUTER JOIN E906OPE
                    E906OPE ON E906OPE.CODEMP = E900COP.CODEMP AND
                    E906OPE.NUMCAD = E900COP.USU_NUMCAD3) LEFT OUTER JOIN E103EQP
                    E103EQP ON
                    E103EQP.CODEMP = E900COP.CODEMP AND E103EQP.CODEQP = E900COP.CODEQP) LEFT
                    OUTER JOIN E103EQP E103EQP ON
                    E103EQP.CODEMP = E900COP.CODEMP AND E103EQP.CODEQP = E900COP.CODEQP)
              LEFT OUTER JOIN E044CCU
                ON E044CCU.CODEMP = E103EQP.CODEMP
               AND E044CCU.CODCCU = E103EQP.CODCCU
              LEFT OUTER JOIN E103GRP E103GRP
                ON E103GRP.CODEMP = E103EQP.CODEMP
               AND E103GRP.CODGRP = E103EQP.CODGRP
              LEFT JOIN E900EOQ
                ON E900EOQ.CODEMP = E900COP.CODEMP
               AND E900EOQ.CODORI = E900COP.CODORI
               AND E900EOQ.NUMORP = E900COP.NUMORP
               AND E900EOQ.SEQEOQ = 1
              LEFT JOIN R999USU
                ON R999USU.CODUSU = E103EMT.USUGER
             WHERE 0 = 0
               AND E900COP.CODEMP = 1
               AND E900COP.CODORI in ('SD', 'MP')
               AND E900COP.SITORP IN ('A', 'L', 'E', 'F')
               AND E900COP.NUMORP = E900COP.NUMORP
               AND E103EQP.CODGRP NOT IN ('3220', '3310')
               AND E900COP.SITORP IN ('A', 'L', 'E')
               AND E900COP.DATGER >= '01/12/2026'
               AND (e103emt.usu_stareg NOT IN ('FINALIZADO','ANDAMENTO') or
                   e103emt.usu_stareg is null)
               AND e103emt.codpri = 'PR0'
            """)
    List<ManutencaoPr0> getPr0Abertas();

    /**
     * Incrementa o contador de escalonamento (e103emt.usu_stausu).
     * Portado de ManutencaoDAO.alterarCadeiaAjuda.
     */
    @SqlUpdate("""
            UPDATE E103EMT
               SET USU_STAUSU = :stausu
             WHERE CODEMP = :codemp
               AND CODEQP = :codeqp
               AND NUMMNT = :nummnt
            """)
    int atualizarCadeiaAjuda(@Bind("stausu") String stausu,
                             @Bind("codemp") int codemp,
                             @Bind("codeqp") String codeqp,
                             @Bind("nummnt") int nummnt);
}
