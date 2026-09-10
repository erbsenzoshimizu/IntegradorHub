package br.com.erbs.integradorhub.dao;

import br.com.erbs.integradorhub.utilitarios.DataUtil;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

/**
 * Repository de notas fiscais de saída (e140ide) via JDBI3 SQL Object.
 *
 * <p>Atualiza a situação do documento eletrônico após autorização da SEFAZ.</p>
 */
public interface NotaFiscalSaidaDAO {

    /**
     * Atualiza e140ide com os dados de autorização da NFC-e.
     *
     * @param chvdoe    chave de acesso do documento eletrônico
     * @param numprt    número do protocolo de autorização
     * @param dataAut   data de autorização (formato ISO-8601 com offset)
     */
    @SqlUpdate("""
            UPDATE E140IDE
               SET SITDOE = 3,
                   NUMPRT = :numprt,
                   DATAUT = :dataaut,
                   HORAUT = :horaut
             WHERE CHVDOE = :chvdoe
            """)
    int autorizarNfce(@Bind("chvdoe") String chvdoe,
                      @Bind("numprt") String numprt,
                      @Bind("dataaut") java.sql.Date dataaut,
                      @Bind("horaut") int horaut);

    /**
     * Conveniência: extrai data/hora do ISO-8601 e delega para {@link #autorizarNfce}.
     */
    static void autorizar(java.util.Map<String, String> nfce) {
        OffsetDateTime offsetDateTime = OffsetDateTime.parse(nfce.get("DataAutorizacao"));
        LocalDate data = offsetDateTime.toLocalDate();
        LocalTime hora = offsetDateTime.toLocalTime();
        int horaInteiro = DataUtil.converteHoraParaInteiro(hora);

        br.com.erbs.integradorhub.conexao.JdbiFactory.onDemand(NotaFiscalSaidaDAO.class)
                .autorizarNfce(
                        nfce.get("ChaveDocumento"),
                        nfce.get("ProtocoloAutorizacao"),
                        java.sql.Date.valueOf(data),
                        horaInteiro);
    }
}
