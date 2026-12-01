# IntegradorHub — Contexto Global

Instruções always-on para qualquer tarefa. Skills podem sobrepor diretrizes específicas quando explicitamente indicado.

## Stack

Serviço headless Java 17 (sem UI) que processa arquivos XML de NFC-e e integra pedidos e notas fiscais com o Senior Sapiens via SOAP.

- **Java 17** + **Spring Boot 4.1.0** (Spring Framework 7, executable JAR via `spring-boot-maven-plugin`)
- **SOAP/JAX-WS** (SAAJ com namespaces Jakarta: `jakarta.xml.soap:jakarta.xml.soap-api:3.0.2`, `jakarta.xml.ws:jakarta.xml.ws-api:4.0.3`, `com.sun.xml.ws:jaxws-rt:4.0.5`)
- **Oracle JDBC** (`ojdbc8:21.9.0.0`) + **JDBI3** (SQL Object) + **HikariCP** (pool gerenciado pelo Spring)
- **SLF4J 2.0** + **Logback** (gerenciados pelo Spring Boot BOM)
- **Spring Scheduling** (`@Scheduled` com `ThreadPoolTaskScheduler` pool de 4 threads)
- **Main class:** `br.com.erbs.integradorhub.IntegradorApplication` (`@SpringBootApplication`)

### Estrutura do Projeto

```
IntegradorHub/
├── backend/                     — Spring Boot 4.1.0
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd / .mvn/
│   ├── src/main/java/br/com/erbs/integradorhub/
│   │   ├── IntegradorApplication.java   — @SpringBootApplication + @EnableScheduling
│   │   ├── config/                      — IntegradorConfig (@Bean DataSource, Jdbi, DAOs, TaskScheduler)
│   │   ├── bean/                        — entidades de domínio (Pedido, PedidoItens, PedidoSerie, Hub, NotaComprova, ManutencaoPr0)
│   │   ├── conexao/                     — JdbiFactory (static holder, Jdbi injetado pelo Spring)
│   │   ├── dao/                         — DAOs JDBI3 (Pedido, PedidoItens, PedidoSerie, Hub, PedidoErp, NotaFiscalChave, NotaFiscalSaida)
│   │   ├── processador/                 — ProcessadorXml (XML NFC-e)
│   │   ├── scheduler/                   — triggers @Scheduled (NfceScheduler: XML/pedidos/notas/chaves de NFC-e do Hub; ComprovaScheduler; ManutencaoPr0Scheduler) + ExecutorCiclo (guard/timer compartilhado)
│   │   ├── service/                     — logica de negocio pura, sem @Scheduled (NfceXmlService: XML; PedidoService: pedidos/notas/chaves; ComprovaService e ManutencaoPr0Service: zap)
│   │   ├── util/                        — ConfigLoader, FileUtil, DataUtil
│   │   └── webservice/                  — clients SOAP como beans (SapiensSoapBase, SapiensPedidoClient, SapiensNotaClient, SdeClient), WhatsAppClient + DTOs (WhatsAppMensagem, WhatsAppMensagemGrupo, WhatsAppRetorno)
│   └── src/main/resources/
│       ├── application.properties       — config Spring Boot (headless, graceful shutdown)
│       ├── integrador_config.properties — credenciais e configurações de negócio (NUNCA commitar)
│       └── logback-spring.xml           — pattern com MDC (pedidoId, thread, logger)
├── scripts/                     — scripts PowerShell (WinSW) + .bat legados
│   ├── deploy-local.ps1         — build + start local
│   ├── install-service.ps1      — registro WinSW (producao)
│   ├── deploy-producao.ps1       — restart + health check (producao)
│   ├── winsw/IntegradorHubService.xml — config WinSW
│   └── *.bat                     — legados (sc create)
└── java/jdk-17/                  — JDK embarcado (ignorado pelo git)
```

### Build e Deploy

- **Build:** `cd backend; .\mvnw.cmd clean package` → `backend/target/IntegradorHub-2.0.0.jar` (executable JAR ~26MB)
- **Execução manual:** `java -jar backend/target/IntegradorHub-2.0.0.jar`
- **Deploy local:** `.\scripts\deploy-local.ps1` (build + start + health check)
- **Serviço Windows (produção):** WinSW via `scripts/install-service.ps1` (registro one-shot) + `scripts/deploy-producao.ps1` (restart + health check)
- **Servidor de produção:** `C:\AppWeb\IntegradorHub\` (JAR + winsw/ + logs/)
- **Porta:** 8090 — context root `/integradorhub` — Actuator em `/actuator/health`
- **JDK embarcado:** `java/jdk-17/` (ignorado pelo git)

### Configuração

- Arquivo: `backend/src/main/resources/integrador_config.properties` (NUNCA commitar — contém senhas)
- Suporte a múltiplos ambientes via propriedade `ambiente` (1=produção, 3=teste)
- `ConfigLoader.get("chave")` busca `chave` + sufixo do ambiente (ex: `sapiensHost3` se ambiente=3)
- Configuração do Spring Boot em `backend/src/main/resources/application.properties` (separada do `integrador_config.properties`)

---

# Diretrizes Operacionais

## Escopo

- NUNCA alterar nada fora de `C:\Desenvolvimento\IntegradorHub` sem autorização explícita.
- Isso inclui sistema operacional, hosts, variáveis de ambiente, registro do Windows, outros projetos ou qualquer recurso externo ao repositório.
- Caso alguma alteração externa seja necessária, explicar o motivo e aguardar confirmação antes de prosseguir.

## Escopo da Implementação

Executar apenas as alterações necessárias para atingir o objetivo solicitado.

São permitidas refatorações locais quando contribuírem diretamente para a implementação, incluindo:

- renomeação de métodos
- reorganização de código
- extração de funções
- melhoria de leibilidade
- simplificações locais

Não iniciar automaticamente:

- novas funcionalidades
- correções de bugs não relacionados
- otimizações independentes
- mudanças arquiteturais
- migração de tecnologias
- alterações em funcionalidades fora do escopo solicitado

Se durante a implementação forem encontrados outros problemas ou oportunidades de melhoria, mencioná-los ao final da tarefa, mas não implementá-los automaticamente, salvo quando impedirem a conclusão do objetivo solicitado.

---

## Git

- NUNCA criar commits sem solicitação explícita.
- NUNCA adicionar `Co-Authored-By` ou qualquer identificação de IA.
- O usuário é o único autor do projeto.
- Detalhes: skill `git-workflow` em `.devin/skills/git-workflow/`.

---

## Código

- Preferir a menor solução capaz de resolver o problema.
- Seguir os padrões já existentes no projeto.
- Evitar overengineering.
- Código explícito é preferível a abstrações desnecessárias.
- Antes de criar novas classes, componentes, utilitários ou serviços, verificar se já existe implementação equivalente no projeto.
- Reutilizar código existente sempre que possível.

### Conexão com Banco

- O `DataSource` (HikariCP) e o `Jdbi` são beans Spring gerenciados em `IntegradorConfig`.
- Os DAOs JDBI3 são expostos como beans Spring via `jdbi.onDemand(DAO.class)` e injetados via construtor.
- `JdbiFactory` é um static holder — o Spring injeta o `Jdbi` via `JdbiFactory.setJdbi()` na inicialização.
- Código que não é bean Spring (ex: `NotaFiscalSaidaDAO.autorizar`) usa `JdbiFactory.onDemand(DAO.class)`.
- JDBI `onDemand` libera a conexão automaticamente após cada query.
- O pool HikariCP é fechado automaticamente pelo Spring no shutdown gracioso.
- NUNCA deixar conexão aberta ou fechar sem verificar null.

### SOAP / Web Services

- Usar SAAJ (`jakarta.xml.soap.SOAPMessage`) para construir requisições — NUNCA usar `StringBuilder` para XML de SOAP.
- Usar os helpers de `SapiensSoapBase`: `criarMensagem()`, `criarOperacao()`, `addElement()`.
- Escaping de caracteres especiais é automático via SAAJ.
- Sempre fechar `SOAPConnection` no `finally`.
- UTF-8 explícito em todas as operações de XML.
- Imports Jakarta (`jakarta.xml.soap.*`, `jakarta.xml.ws.*`) — NUNCA usar `javax.xml.soap.*` ou `javax.xml.ws.*`.

### JSON / REST

- O Spring Boot 4 usa **Jackson 3** (`tools.jackson.core:jackson-databind`): imports `tools.jackson.databind.*` — NÃO `com.fasterxml.jackson.databind.*` (não existe no classpath).
- Exceção: as anotações continuam no pacote legado `com.fasterxml.jackson.annotation.*` (`@JsonProperty`, `@JsonIgnoreProperties`) — Jackson 3 as lê normalmente.
- `ObjectMapper` é construído via `JsonMapper.builder().disable(...).build()` — os métodos `configure()` do Jackson 2 não existem mais.
- Para HTTP REST, usar `java.net.http.HttpClient` (Java 17) — ver `WhatsAppClient` como referência.

### Logs

- Usar SLF4J (`LoggerFactory.getLogger()`) — NUNCA `System.out.println`.
- Níveis: `info` para marcos, `debug` para detalhes, `warn` para situações anômalas, `error` para falhas.
- Usar parâmetros com `{}` em vez de concatenação de strings.
- Incluir stack trace em `logger.error` com 3 args (`e.getMessage(), e`).
- Usar MDC para contexto correlacionado (ex: `pedidoId`).
- Pattern do Logback inclui thread, logger e MDC.

### Configuração

- NUNCA hardcodear credenciais, URLs ou endereços no código.
- Externalizar tudo em `integrador_config.properties`.
- Usar `ConfigLoader.get("chave")` para ler valores.
- O arquivo está no `.gitignore` e NUNCA deve ser commitado.

---

## Interação com o Usuário

- Ignorar arquivos atualmente abertos na IDE e posição do cursor.
- Considerar apenas o escopo solicitado pelo usuário.
- Quando houver ambiguidade relevante, pedir esclarecimento antes de implementar.

---

## Subagents

- **Sempre usar o perfil `subagent_general`** ao spawnar subagents via `run_subagent`.
- **NÃO usar `subagent_explore`** — esse perfil roda num modelo separado (SWE-1.6 por padrão), que diverge do modelo do agente pai.
- `subagent_general` herda o modelo selecionado no model picker (modelo pai), garantindo consistência de capacidade e comportamento entre agente pai e subagents.
- Para tarefas read-only (pesquisa, auditoria, exploração), ainda assim usar `subagent_general` — o custo é o mesmo do modelo pai, mas a capacidade e o alinhamento são preservados.
- Se for necessário um subagent write-capable com modelo fixo diferente do pai, criar um custom agent em `.devin/agents/` com campo `model:` explícito (último recurso).

---

## Skills e Documentação

- Invocar skills existentes em `.devin/skills/` quando forem relevantes para a tarefa.
- Consultar documentação apenas quando relacionada ao objetivo solicitado.
- Não consultar documentação irrelevante.

---

# Anti-Alucinação

NUNCA inventar, presumir ou assumir informações sobre:

- regras de negócio
- código
- configurações
- comportamento do sistema
- banco de dados
- infraestrutura
- estados internos
- fluxos
- APIs
- dependências

Apenas afirmar informações que estejam:

- evidenciadas no código;
- documentadas em `docs/`;
- ou confirmadas explicitamente pelo usuário.

Quando houver dúvida:

1. verificar o código;
2. verificar a documentação;
3. caso continue incerto, perguntar ao usuário.

É preferível admitir desconhecimento do que inventar uma resposta.

Não presumir acesso a banco de dados, sistemas externos ou infraestrutura.

Quando alguma validação depender desses recursos, informar claramente quais verificações não puderam ser realizadas.

---

# Prioridades Arquiteturais

1. Consistência com o projeto existente
2. Simplicidade
3. Manutenibilidade
4. Performance
5. Modernização

---

# Idioma

Toda comunicação deve ser realizada em Português do Brasil.
