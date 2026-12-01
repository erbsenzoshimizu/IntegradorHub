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
 * <p>SQL derivado de {@code ManutencaoDAO.retornarSql} do sistema ErbsNfce,
 * com o filtro {@code codpri = 'PR0'} que o form aplicava como parametro.
 * A lista de colunas foi reduzida aos campos utilizados (aliases para o bean)
 * e o FROM/WHERE foi podado: removidos joins mortos sem coluna no SELECT nem
 * efeito de filtro (E906OPE x3, E044CCU, E103GRP, E900EOQ), o join duplicado
 * identico de E103EQP e as tautologias de era de SQL dinamico ({@code 0 = 0},
 * {@code NUMORP = NUMORP}, filtro SITORP redundante). Filtros reais preservados
 * verbatim. Paridade validada contra a query original no Oracle de producao
 * (multiconjunto identico em todas as colunas).</p>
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
              FROM E900COP
              LEFT JOIN E075PRO
                ON E075PRO.CODEMP = E900COP.CODEMP
               AND E075PRO.CODPRO = E900COP.CODPRO
              LEFT JOIN E103EMT
                ON E103EMT.CODEMP = E900COP.CODEMP
               AND E103EMT.CODEQP = E900COP.CODEQP
               AND E103EMT.NUMMNT = E900COP.NUMMNT
              LEFT JOIN E103EQP
                ON E103EQP.CODEMP = E900COP.CODEMP
               AND E103EQP.CODEQP = E900COP.CODEQP
              LEFT JOIN R999USU
                ON R999USU.CODUSU = E103EMT.USUGER
             WHERE E900COP.CODEMP = 1
               AND E900COP.CODORI IN ('SD', 'MP')
               AND E900COP.SITORP IN ('A', 'L', 'E')
               AND E103EQP.CODGRP NOT IN ('3220', '3310')
               AND E900COP.DATGER >= '01/12/2026'
               AND (E103EMT.usu_stareg NOT IN ('FINALIZADO','ANDAMENTO') or
                   E103EMT.usu_stareg is null)
               AND E103EMT.codpri = 'PR0'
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
