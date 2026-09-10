package br.com.erbs.integradorhub.dao;

import br.com.erbs.integradorhub.conexao.OracleConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class NotaFiscalChaveDAO {

    private static final Logger logger = LoggerFactory.getLogger(NotaFiscalChaveDAO.class);

    private String retornarSql() {
        return "select e140ide.chvdoe\n"
                + "  from e140ide\n"
                + "  left join e140nfv\n"
                + "    on e140nfv.codemp = e140ide.codemp\n"
                + "   and e140nfv.codfil = e140ide.codfil\n"
                + "   and e140nfv.numnfv = e140ide.numnfv\n"
                + "   and e140nfv.codsnf = e140ide.codsnf\n"
                + " where 0 = 0\n"
                + "   and e140ide.codemp = 1\n"
                + "   and e140ide.sitdoe = 3\n"
                + "   and e140nfv.sitnfv = 2\n"
                + "   and e140ide.codsnf = 'NFC'\n";
    }

    public String getChave(String pesquisaPor, String pesquisa) throws SQLException {
        String resultado = "";
        String sqlSelect = retornarSql();
        if (!pesquisa.equals("")) {
            sqlSelect += pesquisa;
        }
        logger.debug("SQL NotaFiscalChaveDAO.getChave: {}", sqlSelect);

        try (Connection con = OracleConnection.openConnection();
             PreparedStatement pst = con.prepareStatement(sqlSelect);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                resultado = rs.getString("chvdoe");
            }
        } catch (SQLException ex) {
            logger.error("Erro ao consultar chave da nota fiscal: {}", ex.getMessage(), ex);
            throw ex;
        }
        return resultado;
    }
}
