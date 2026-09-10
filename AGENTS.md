# IntegradorHub — Contexto Global

Instruções always-on para qualquer tarefa. Skills podem sobrepor diretrizes específicas quando explicitamente indicado.

## Stack

Serviço headless Java 17 (sem UI) que processa arquivos XML de NFC-e e integra pedidos e notas fiscais com o Senior Sapiens via SOAP.

- **Java 17** + **Maven** (fat JAR via Shade plugin)
- **SOAP/JAX-WS** (SAAJ, `javax.xml.ws:jaxws-api:2.3.1`, `com.sun.xml.ws:jaxws-rt:2.3.3`, `saaj-impl:1.5.2`)
- **Oracle JDBC** (`ojdbc8:21.9.0.0`)
- **SLF4J 2.0.9** + **Logback 1.4.11**
- **Main class:** `br.com.erbs.integradorhub.IntegradorApplication`

### Estrutura de Pacotes

```
br.com.erbs.integradorhub
├── IntegradorApplication.java   — entry point (shutdown hook + CountDownLatch)
├── bean/                        — Pedido, PedidoItens, PedidoSerie, Hub
├── conexao/                     — OracleConnection
├── dao/                         — DAOs (Pedido, PedidoItens, PedidoSerie, Hub, PedidoErp, NotaFiscalChave, NotaFiscalSaida)
├── principal/                   — Cancelamento, Inutilizacao, ValidaXMLComXSD (legado)
├── processador/                 — ProcessadorXml (XML NFC-e)
├── service/                     — IntegradorService (scheduler 10s), IntegradorPedidoService (pedidos→notas→chaves)
├── util/                        — ConfigLoader
├── utilitarios/                 — FileUtil, DataUtil
└── webservice/                  — WsSapiensBase, WsPedidoErp, WsNotaErp, WebServiceSDE
```

### Build e Deploy

- **Build:** `.\mvnw.cmd clean package` → `target/IntegradorHub-1.0.jar` (fat JAR ~13MB)
- **Execução manual:** `java -jar target/IntegradorHub-1.0.jar`
- **Serviço Windows:** scripts em `scripts/` (install-service.bat, start-service.bat, stop-service.bat, etc.)
- **JDK embarcado:** `java/jdk-17/` (ignorado pelo git)

### Configuração

- Arquivo: `src/main/resources/integrador_config.properties` (NUNCA commitar — contém senhas)
- Suporte a múltiplos ambientes via propriedade `ambiente` (1=produção, 3=teste)
- `ConfigLoader.get("chave")` busca `chave` + sufixo do ambiente (ex: `sapiensHost3` se ambiente=3)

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

- Usar `OracleConnection.openConnection()` dentro de try-with-resources.
- Cada operação de DAO abre e fecha sua própria conexão (padrão existente).
- NUNCA deixar conexão aberta ou fechar sem verificar null.

### SOAP / Web Services

- Usar SAAJ (`SOAPMessage`) para construir requisições — NUNCA usar `StringBuilder` para XML de SOAP.
- Usar os helpers de `WsSapiensBase`: `criarMensagem()`, `criarOperacao()`, `addElement()`.
- Escaping de caracteres especiais é automático via SAAJ.
- Sempre fechar `SOAPConnection` no `finally`.
- UTF-8 explícito em todas as operações de XML.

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
