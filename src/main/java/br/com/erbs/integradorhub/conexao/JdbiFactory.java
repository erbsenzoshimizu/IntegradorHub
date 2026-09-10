package br.com.erbs.integradorhub.conexao;

import br.com.erbs.integradorhub.util.ConfigLoader;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.statement.SqlStatements;
import org.jdbi.v3.sqlobject.SqlObjectPlugin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;

/**
 * Fábrica singleton do {@link Jdbi} com pool HikariCP.
 *
 * <p>Substitui o antigo {@code OracleConnection.openConnection()} que abria/fechava
 * uma conexão por operação. Com HikariCP, as conexões são reaproveitadas do
 * pool, reduzindo latência e carga no Oracle.</p>
 *
 * <p>O {@link Jdbi} é thread-safe e pode ser compartilhado entre os DAOs.
 * O {@link HikariDataSource} é fechado no shutdown da aplicação via
 * {@link #close()}.</p>
 */
public final class JdbiFactory {

    private static final Logger logger = LoggerFactory.getLogger(JdbiFactory.class);

    private static HikariDataSource dataSource;
    private static Jdbi jdbi;

    private JdbiFactory() {
    }

    /**
     * Inicializa o pool HikariCP e o Jdbi. Idempotente — só inicializa uma vez.
     */
    public static synchronized Jdbi getJdbi() {
        if (jdbi != null) {
            return jdbi;
        }

        String url = ConfigLoader.get("urlDB");
        String user = ConfigLoader.get("userDB");
        String password = ConfigLoader.get("passwordDB");

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setDriverClassName("oracle.jdbc.driver.OracleDriver");

        // Dimensionamento para ~1000 pedidos/notas por mês:
        //   - ~45 pedidos/dia (22 dias úteis)
        //   - ~4,5 pedidos/hora → 1 pedido a cada ~13 min
        //   - Scheduler single-thread (AtomicBoolean guard) → concorrência real = 1
        //   - JDBI onDemand libera conexão após cada query; durante chamadas SOAP
        //     (segundos) nenhuma conexão fica retida
        //   - Pool: 1 conexão para o scheduler + 1 para queries administrativas
        //     + 1 margem = 3
        config.setMaximumPoolSize(3);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);
        config.setPoolName("IntegradorHubPool");
        config.setLeakDetectionThreshold(60000);

        // Cache de prepared statements do Oracle
        config.addDataSourceProperty("oracle.jdbc.implicitCachingEnabled", "true");
        config.addDataSourceProperty("oracle.jdbc.maxStatements", "250");

        dataSource = new HikariDataSource(config);

        jdbi = Jdbi.create(dataSource);
        jdbi.installPlugin(new SqlObjectPlugin());
        jdbi.getConfig(SqlStatements.class).setQueryTimeout(45);

        logger.info("JdbiFactory inicializado. Pool: {}", config.getPoolName());
        return jdbi;
    }

    /**
     * Cria um repositório on-demand (proxy thread-safe).
     */
    public static <T> T onDemand(Class<T> repositoryType) {
        return getJdbi().onDemand(repositoryType);
    }

    /**
     * Fecha o pool — chamar no shutdown da aplicação.
     */
    public static synchronized void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            logger.info("Fechando pool HikariCP...");
            dataSource.close();
            logger.info("Pool HikariCP fechado.");
        }
        dataSource = null;
        jdbi = null;
    }

    /**
     * Expõe o DataSource (para casos que precisam de Connection direta).
     */
    public static synchronized DataSource getDataSource() {
        getJdbi();
        return dataSource;
    }
}
