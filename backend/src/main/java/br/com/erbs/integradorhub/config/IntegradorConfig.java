package br.com.erbs.integradorhub.config;

import br.com.erbs.integradorhub.conexao.JdbiFactory;
import br.com.erbs.integradorhub.dao.HubDAO;
import br.com.erbs.integradorhub.dao.ManutencaoPr0DAO;
import br.com.erbs.integradorhub.dao.NotaComprovaDAO;
import br.com.erbs.integradorhub.dao.NotaFiscalChaveDAO;
import br.com.erbs.integradorhub.dao.NotaFiscalSaidaDAO;
import br.com.erbs.integradorhub.dao.PedidoDAO;
import br.com.erbs.integradorhub.dao.PedidoErpDAO;
import br.com.erbs.integradorhub.dao.PedidoItensDAO;
import br.com.erbs.integradorhub.dao.PedidoSerieDAO;
import br.com.erbs.integradorhub.util.ConfigLoader;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.statement.SqlStatements;
import org.jdbi.v3.sqlobject.SqlObjectPlugin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import javax.sql.DataSource;

/**
 * Configuracao central do IntegradorHub.
 *
 * <p>O {@link DataSource} (HikariCP) e o {@link Jdbi} sao gerenciados pelo Spring.
 * Os DAOs JDBI3 sao expostos como beans Spring via {@code jdbi.onDemand()}.</p>
 *
 * <p>O {@link JdbiFactory} recebe a instancia de {@link Jdbi} via
 * {@link JdbiFactory#setJdbi(Jdbi)} para que codigo que ainda usa acesso
 * estatico (ex: {@code NotaFiscalSaidaDAO.autorizar}) continue funcionando.</p>
 */
@Configuration
public class IntegradorConfig implements SchedulingConfigurer {

    private static final Logger logger = LoggerFactory.getLogger(IntegradorConfig.class);

    @Bean
    public DataSource dataSource() {
        ConfigLoader.carregar();

        String url = ConfigLoader.get("urlDB");
        String user = ConfigLoader.get("userDB");
        String password = ConfigLoader.get("passwordDB");

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setDriverClassName("oracle.jdbc.driver.OracleDriver");

        // Dimensionamento para ~1000 pedidos/notas por mes:
        //   - ~45 pedidos/dia (22 dias uteis)
        //   - ~4,5 pedidos/hora -> 1 pedido a cada ~13 min
        //   - Scheduler single-thread (AtomicBoolean guard) -> concorrencia real = 1
        //   - JDBI onDemand libera conexao apos cada query; durante chamadas SOAP
        //     (segundos) nenhuma conexao fica retida
        //   - Pool: 1 conexao para o scheduler + 1 para queries administrativas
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

        logger.info("DataSource HikariCP inicializado. Pool: {}", config.getPoolName());
        return new HikariDataSource(config);
    }

    @Bean
    public Jdbi jdbi(DataSource dataSource) {
        Jdbi jdbi = Jdbi.create(dataSource);
        jdbi.installPlugin(new SqlObjectPlugin());
        jdbi.getConfig(SqlStatements.class).setQueryTimeout(45);

        // Permite que codigo estatico (NotaFiscalSaidaDAO.autorizar) acesse o Jdbi
        JdbiFactory.setJdbi(jdbi);

        logger.info("Jdbi inicializado com SqlObjectPlugin e queryTimeout=45s");
        return jdbi;
    }

    // ===== DAOs JDBI3 como beans Spring =====

    @Bean
    public PedidoDAO pedidoDAO(Jdbi jdbi) {
        return jdbi.onDemand(PedidoDAO.class);
    }

    @Bean
    public PedidoItensDAO pedidoItensDAO(Jdbi jdbi) {
        return jdbi.onDemand(PedidoItensDAO.class);
    }

    @Bean
    public PedidoSerieDAO pedidoSerieDAO(Jdbi jdbi) {
        return jdbi.onDemand(PedidoSerieDAO.class);
    }

    @Bean
    public HubDAO hubDAO(Jdbi jdbi) {
        return jdbi.onDemand(HubDAO.class);
    }

    @Bean
    public PedidoErpDAO pedidoErpDAO(Jdbi jdbi) {
        return jdbi.onDemand(PedidoErpDAO.class);
    }

    @Bean
    public NotaFiscalChaveDAO notaFiscalChaveDAO(Jdbi jdbi) {
        return jdbi.onDemand(NotaFiscalChaveDAO.class);
    }

    @Bean
    public NotaFiscalSaidaDAO notaFiscalSaidaDAO(Jdbi jdbi) {
        return jdbi.onDemand(NotaFiscalSaidaDAO.class);
    }

    @Bean
    public NotaComprovaDAO notaComprovaDAO(Jdbi jdbi) {
        return jdbi.onDemand(NotaComprovaDAO.class);
    }

    @Bean
    public ManutencaoPr0DAO manutencaoPr0DAO(Jdbi jdbi) {
        return jdbi.onDemand(ManutencaoPr0DAO.class);
    }

    // ===== TaskScheduler com pool de 6 threads (um por ciclo) =====

    @Bean
    public ThreadPoolTaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(6);
        scheduler.setThreadNamePrefix("Integrador-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        scheduler.setAwaitTerminationSeconds(30);
        return scheduler;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.setTaskScheduler(taskScheduler());
    }
}
