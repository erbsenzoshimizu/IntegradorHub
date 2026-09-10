# Scripts - IntegradorHub

## Scripts locais (livres quando solicitado "deploy")

- `deploy-local.ps1` — Build do JAR executavel (Spring Boot, Tomcat embarcado) + stop do processo local anterior + start do novo processo + health check no Actuator

## Scripts de producao (USO RESTRITO — exigem solicitacao explicita do usuario)

- `install-service.ps1` — Registro one-shot do servico Windows `IntegradorHub` via WinSW. Executar UMA VEZ no servidor, como administrador. Suporta `-Uninstall` para remover.
- `deploy-producao.ps1` — Restart do servico + health check no Actuator. Executado NO SERVIDOR apos copiar o novo JAR sobre `C:\AppWeb\IntegradorHub\IntegradorHub.jar`. Exige confirmacao `SIM`.
- `winsw/IntegradorHubService.xml` — Config do WinSW (executable, arguments, log rotation, onfailure, startmode).

## Deploy em producao

A aplicacao roda como **servico Windows** via WinSW.

### Layout no servidor

```
C:\AppWeb\IntegradorHub\
  IntegradorHub.jar
  winsw\
    IntegradorHubService.exe   (binario WinSW renomeado — NAO commitado)
    IntegradorHubService.xml
  logs\
    IntegradorHubService.out.log
    IntegradorHubService.err.log
    integradorhub.log           (Logback via -Dlogging.file.name)
```

### Pre-requisitos no servidor

- Java 17+ em `C:\App\Java\x64\openjdk17\bin\java.exe` (caminho absoluto, sem `JAVA_HOME`)
- WinSW: baixar `WinSW-x64.exe` em https://github.com/winsw/winsw/releases e renomear para `C:\AppWeb\IntegradorHub\winsw\IntegradorHubService.exe`
- Copiar `scripts/winsw/IntegradorHubService.xml` para `C:\AppWeb\IntegradorHub\winsw\`
- Copiar `scripts/install-service.ps1` e `scripts/deploy-producao.ps1` para o servidor
- Arquivo `integrador_config.properties` em `C:\AppWeb\IntegradorHub\` (ou no classpath do JAR)

### Instalacao do servico (uma vez)

1. Copiar o JAR buildado (`backend/target/IntegradorHub-*.jar`) para `C:\AppWeb\IntegradorHub\IntegradorHub.jar`.
2. Executar como admin: `.\install-service.ps1`
   - Registra o servico (`IntegradorHubService.exe install`)
   - Inicia o servico (`IntegradorHubService.exe start`)
   - Poll em `/actuator/health` ate 200 ou timeout

### Atualizacao do JAR (rotina)

1. Na maquina de desenvolvimento: `cd backend; .\mvnw.cmd clean package`
2. Copiar `backend/target/IntegradorHub-*.jar` sobre `C:\AppWeb\IntegradorHub\IntegradorHub.jar` no servidor.
3. No servidor: `.\deploy-producao.ps1`
   - Confirmacao `SIM`
   - `Restart-Service IntegradorHub` (WinSW para o JAR antigo e sobe o novo)
   - Poll em `/actuator/health` ate 200 ou timeout
   - Em falha: alerta para rollback manual (sem backup automatico)

### Rollback

Manual: recopiar o JAR anterior sobre `C:\AppWeb\IntegradorHub\IntegradorHub.jar` e executar `.\deploy-producao.ps1` novamente.

### Parametros fixos

- **Porta interna:** 8090 (do `application.properties`, sem profile `prod`)
- **Context root:** `/integradorhub` (do `application.properties`)
- **Java:** `C:\App\Java\x64\openjdk17\bin\java.exe`
- **JVM:** `-Xms256m -Xmx1g -Duser.timezone=America/Sao_Paulo`
- **Auto-restart:** WinSW `<onfailure>` com delays 10s/20s/60s
- **Start no boot:** `StartMode=Automatic`
- **Logs:** WinSW rotaciona stdout/stderr em `logs\` (10MB x 8 arquivos) + Logback em `integradorhub.log`

### Fora de escopo

- Sem monitoracao continua (Task Scheduler, Prometheus, etc.)
- Sem backup automatico no `deploy-producao.ps1`
- Sem CI/CD — deploy manual

## Deploy local (desenvolvimento)

- **Comando:** `.\scripts\deploy-local.ps1` (a partir da raiz do projeto)
- **O que faz:** `mvnw clean package` (JAR) → stop do processo Java anterior → `java -jar` em background → health check no Actuator
- **URL:** http://localhost:8090/integradorhub/actuator/health
- **Context root:** `/integradorhub` (definido em `server.servlet.context-path` no `application.properties`)
- **JAR:** `backend/target/IntegradorHub-2.0.0.jar`
