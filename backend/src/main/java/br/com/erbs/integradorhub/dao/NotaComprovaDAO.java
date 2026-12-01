package br.com.erbs.integradorhub.dao;

import br.com.erbs.integradorhub.bean.NotaComprova;
import org.jdbi.v3.sqlobject.config.RegisterBeanMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;

import java.util.List;

/**
 * Repository de comprova (confirmacao de entrega via WhatsApp) via JDBI3 SQL Object.
 *
 * <p>SQL portado de {@code NotaDAO.getNotasComprova} do sistema ErbsNfce.
 * Diferenca em relacao ao original: o link do portal e montado em Java
 * (configuravel) e a clausula de {@code usu_frepes} implementa o esquema de
 * retentativa (0 = pendente, 1 = sucesso, -1..-(N-1) = falhas, -N = desistiu).</p>
 */
@RegisterBeanMapper(NotaComprova.class)
public interface NotaComprovaDAO {

    @SqlQuery("""
            SELECT nfv.codemp AS empresa,
                   nfv.codfil AS filial,
                   nfv.codcli AS cliente,
                   nfv.numnfv AS nota,
                   nfv.codsnf AS serie,
                   nfv.datemi AS emissao,
                   nfv.codrep AS representante,
                   cli.foncl5 AS telefone,
                   cli.nomcli AS "nomeCliente",
                   ide.chvdoe AS chave,
                   NVL(nfv.usu_frepes, 0) AS tentativas
              FROM e140nfv nfv
              LEFT JOIN e140ide ide
                ON ide.codemp = nfv.codemp
               AND ide.codfil = nfv.codfil
               AND ide.numnfv = nfv.numnfv
               AND ide.codsnf = nfv.codsnf
              LEFT JOIN e085cli cli
                ON cli.codcli = nfv.codcli
             WHERE nfv.codemp = 1
               AND nfv.datemi >= TO_DATE('01/04/2026', 'DD/MM/YYYY')
               AND nfv.codfpg = 4
               AND nfv.sitnfv = 2
               AND ide.sitdoe = 3
               AND NVL(nfv.usu_frepes, 0) <= 0
               AND NVL(nfv.usu_frepes, 0) > -:maxTentativas
               AND TRIM(cli.foncl5) IS NOT NULL
               AND nfv.codrep IN
                   (SELECT usu_codrep FROM usu_thub WHERE usu_lishub = 'S')
             ORDER BY nfv.datemi DESC,
                      nfv.numnfv DESC
            """)
    List<NotaComprova> getNotasPendentes(@Bind("maxTentativas") int maxTentativas);

    /**
     * Atualiza e140nfv.usu_frepes: 1 = enviado com sucesso,
     * valor negativo = contador de tentativas com falha.
     */
    @SqlUpdate("""
            UPDATE e140nfv
               SET usu_frepes = :valor
             WHERE codemp = :empresa
               AND codfil = :filial
               AND numnfv = :nota
               AND codcli = :cliente
            """)
    int atualizarFrepes(@Bind("valor") int valor,
                        @Bind("empresa") int empresa,
                        @Bind("filial") int filial,
                        @Bind("nota") int nota,
                        @Bind("cliente") int cliente);

    /**
     * Registra o identificador da mensagem enviada no pedido Hub
     * (portado de NotaDAO.confirmarEntregaZapPedido — filial fixa 1, como no original).
     */
    @SqlUpdate("""
            UPDATE usu_thubped
               SET usu_chvbol = :mensagem
             WHERE usu_codemp = :empresa
               AND usu_codfil = 1
               AND usu_numnfv = :nota
               AND usu_codcli = :cliente
            """)
    int registrarEnvioPedido(@Bind("mensagem") String mensagem,
                             @Bind("empresa") int empresa,
                             @Bind("nota") int nota,
                             @Bind("cliente") int cliente);
}
