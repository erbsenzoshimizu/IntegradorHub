package br.com.erbs.integradorhub.conexao;

import org.jdbi.v3.core.Jdbi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Holder estatico do {@link Jdbi} gerenciado pelo Spring.
 *
 * <p>O {@link Jdbi} e injetado pelo Spring via
 * {@link br.com.erbs.integradorhub.config.IntegradorConfig#jdbi(DataSource)}.
 * O acesso estatico e mantido para codigo que nao e um bean Spring
 * (ex: {@code NotaFiscalSaidaDAO.autorizar}).</p>
 *
 * <p>O {@link Jdbi} e thread-safe e pode ser compartilhado entre os DAOs.
 * O pool HikariCP e fechado automaticamente pelo Spring no shutdown.</p>
 */
public final class JdbiFactory {

    private static final Logger logger = LoggerFactory.getLogger(JdbiFactory.class);

    private static Jdbi jdbi;

    private JdbiFactory() {
    }

    /**
     * Define o {@link Jdbi} gerenciado pelo Spring. Chamado em
     * {@link br.com.erbs.integradorhub.config.IntegradorConfig#jdbi(DataSource)}.
     */
    public static synchronized void setJdbi(Jdbi jdbi) {
        JdbiFactory.jdbi = jdbi;
        logger.info("JdbiFactory inicializado com Jdbi gerenciado pelo Spring");
    }

    /**
     * Retorna o {@link Jdbi} injetado pelo Spring.
     *
     * @throws IllegalStateException se o Spring ainda nao chamou {@link #setJdbi(Jdbi)}
     */
    public static synchronized Jdbi getJdbi() {
        if (jdbi == null) {
            throw new IllegalStateException(
                    "JdbiFactory nao inicializado. O Spring deve chamar setJdbi() na inicializacao.");
        }
        return jdbi;
    }

    /**
     * Cria um repositorio on-demand (proxy thread-safe).
     */
    public static <T> T onDemand(Class<T> repositoryType) {
        return getJdbi().onDemand(repositoryType);
    }

    /**
     * No-op — o pool HikariCP e fechado automaticamente pelo Spring no shutdown.
     */
    public static synchronized void close() {
        // Spring gerencia o ciclo de vida do DataSource
    }
}
