package br.com.erbs.integradorhub.nfce.dao;

import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlQuery;

/**
 * Repository de chave de acesso de NFC-e (e140ide/e140nfv) via JDBI3 SQL Object.
 */
public interface NotaFiscalChaveDAO {

    @SqlQuery("""
            SELECT e140ide.chvdoe
              FROM e140ide
              LEFT JOIN e140nfv
                ON e140nfv.codemp = e140ide.codemp
               AND e140nfv.codfil = e140ide.codfil
               AND e140nfv.numnfv = e140ide.numnfv
               AND e140nfv.codsnf = e140ide.codsnf
             WHERE e140ide.codemp = 1
               AND e140ide.sitdoe = 3
               AND e140nfv.sitnfv = 2
               AND e140ide.codsnf = 'NFC'
               AND e140ide.codfil = :codfil
               AND e140ide.numnfv = :numnfv
            """)
    String getChaveByFilialAndNumero(@Bind("codfil") int codfil, @Bind("numnfv") int numnfv);
}
