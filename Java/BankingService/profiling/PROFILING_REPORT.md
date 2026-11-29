# Guia e Relatório de Profiling — BankingService (VisualVM, JFR & JDK Mission Control)

Este documento reúne os procedimentos práticos e os resultados reais de profiling obtidos no **BankingService** (Java 21 + Quarkus Reativo) utilizando **VisualVM**, **Java Flight Recorder (JFR)** e **JDK Mission Control (JMC)**.

---

## 1. Monitoramento com VisualVM (Local e Remoto via JMX)

### Anexando a processos Java locais
1. Inicie o `BankingService` empacotado (`mvn -B package -DskipTests`) usando o script [`start-with-jfr.ps1`](start-with-jfr.ps1) (com `-EnableJmx` se quiser acesso via JMX na porta `9010`):
   ```powershell
   .\profiling\start-with-jfr.ps1 -Profile default -EnableJmx
   ```
2. Abra o **VisualVM** (`visualvm`). No painel **Applications**, selecione `quarkus-run.jar` em **Local** (ou adicione uma conexão **JMX** em `localhost:9010`).

### O que observar no Overview, Monitor, Threads e Visual GC
- **Overview:** confirme as flags da JVM (`-XX:StartFlightRecording`, `-Xlog:gc*`, `-Djava.util.logging.manager=org.jboss.logmanager.LogManager`) e propriedades do Quarkus.
- **Monitor (CPU, Heap, Metaspace, GC):**
  - Observe o padrão "dente de serra" do Heap: alocações rápidas durante rajadas HTTP seguidas de coleta jovem limpa (G1GC) retornando à linha base. Se o piso do Old Gen subir continuamente após vários GCs completos, há risco de retenção de objetos / vazamento.
  - Instale o plugin **Visual GC** para acompanhar Eden, Survivor (`S0`/`S1`), Old Gen e Metaspace separadamente.
- **Threads:**
  - Diferencie as threads de Event Loop do Netty/Vert.x (`vert.x-eventloop-thread-*` — poucas threads em estado *Running*/*Wait* epoll) das threads de worker (`executor-thread-*`).
  - Threads de Event Loop presas em `MONITOR` (contenção de lock) ou `WAIT`/`TIMED_WAITING` prolongado dentro de chamadas síncronas indicam quebra do modelo não bloqueante.
- **Snapshots sob carga (Sampler / Profiler):**
  1. Na aba **Sampler -> CPU** e **Memory**, clique em **Sample** enquanto dispara carga concorrente (`.\profiling\profile-jfr.ps1 -GenerateLoad`).
  2. Clique em **Snapshot** para congelar a árvore de chamadas (Hot Spots) e o delta de bytes alocados por classe, permitindo comparar estado ocioso vs pico de requisições.

---

## 2. Java Flight Recorder (JFR) em Produção e Sob Demanda

### Startup com JFR contínuo (baixo overhead < 1%)
As flags configuradas em [`start-with-jfr.ps1`](start-with-jfr.ps1) e [`start-with-jfr.sh`](start-with-jfr.sh) habilitam buffer circular em disco (`maxsize=100m`, `maxage=1h`, `dumponexit=true`) e stack depth de 128 frames:

```bash
java \
  -XX:StartFlightRecording=name=banking-service-prod,settings=default,disk=true,maxsize=100m,maxage=1h,dumponexit=true,filename=profiling/banking-service-prod.jfr \
  -XX:FlightRecorderOptions=stackdepth=128 \
  -Xlog:gc*:file=profiling/gc.log:time,uptime,level,tags \
  -Djava.util.logging.manager=org.jboss.logmanager.LogManager \
  -jar target/quarkus-app/quarkus-run.jar
```

Em container Docker ([`docker-compose.yml`](../docker-compose.yml)), é possível injetar as mesmas flags dinamicamente via `JAVA_PROFILING_OPTS`:

```powershell
$env:JAVA_PROFILING_OPTS="-XX:StartFlightRecording=name=banking-prod,settings=default,disk=true,maxsize=100m,filename=/tmp/banking.jfr"
docker compose up -d banking-service
```

### Captura sob demanda com carga (`jcmd` + `jstat` + `jfr`)
Para investigar um pico sem reiniciar a JVM em execução, utilize [`profile-jfr.ps1`](profile-jfr.ps1) (ou [`profile-jfr.sh`](profile-jfr.sh)):

```powershell
# Grava 30s com perfil detalhado (settings=profile), gera carga concorrente, captura thread dump e resume no terminal:
.\profiling\profile-jfr.ps1 -DurationSeconds 30 -GenerateLoad
```

### Evento de negócio customizado (`AgenciaJfrEvent`)
A classe [`AgenciaJfrEvent`](../src/main/java/com/alura/agencias/observability/AgenciaJfrEvent.java) estende `jdk.jfr.Event` com `@Name("com.alura.banking.AgenciaOperation")` e `@StackTrace(false)` (baixo overhead), registrando em [`AgenciaService`](../src/main/java/com/alura/agencias/service/AgenciaService.java):
- `operation` (`cadastrar`, `buscarPorId`), `cnpj`, `agenciaId`, `cacheHit` (`true`/`false`), `outcome` (`SUCCESS`, `ERROR`, `CANCELLED`), `errorType` e `threadName`.

---

## 3. Análise no JDK Mission Control (JMC)

1. Abra o JDK Mission Control (`jmc`) e importe qualquer `.jfr` capturado (`File -> Open File...`, por exemplo `target\profiling\banking-service-quarkus.jfr` ou `target\profiling\agencia-service-unit.jfr` gerados pelos testes).
2. **Automated Analysis:** verifique primeiro os alertas automáticos (GC pauses, allocation pressure, thread contention, exceptions).
3. **Method Profiling & Flame Graphs:**
   - Acesse **Method Profiling** e a aba **Flame Graph** para visualizar o caminho quente da pilha de chamadas (`io.netty.channel.*`, `com.alura.agencias.*`, Jackson, Prometheus).
   - Blocos largos horizontais apontam onde a CPU permaneceu mais tempo (ex.: serialização JSON, coleta de métricas ou chamadas externas).
4. **Memory / TLAB Allocations:**
   - Verifique **TLAB Allocations** e **Garbage Collections** para detectar excesso de alocação de `byte[]`, `String` ou arrays temporários durante serialização/logs.
5. **Threads & Lock Instances:**
   - Analise **Java Application -> Threads** e **Lock Instances** em busca de eventos `jdk.JavaMonitorEnter`, `jdk.JavaMonitorWait` ou `jdk.ThreadPark` prolongados dentro do Event Loop Vert.x.
6. **Event Browser (`BankingService -> Business -> Agencia Operation`):**
   - Filtre pelo evento `com.alura.banking.AgenciaOperation` para cruzar duração por operação, taxa de `cacheHit` em `buscarPorId` e incidência de `errorType` por thread.

---

## 4. Resultados Medidos na Sessão Real de Profiling (JDK 21.0.12.1)

Os testes automatizados [`AgenciaProfilingTest`](../src/test/java/com/alura/agencias/profiling/AgenciaProfilingTest.java) (60 requisições HTTP simultâneas em 12 threads contra `/agencias`, `/agencias/1`, `/agencias/stream`, `/metrics` e `/q/health/live`) e [`JfrProfilingTest`](../src/test/java/com/alura/agencias/profiling/JfrProfilingTest.java) (20 rajadas concorrentes em 8 threads sobre `AgenciaService`) geraram duas gravações inspecionadas diretamente com `jfr.exe`:

### 4.1 Gravação Quarkus sob carga (`target/profiling/banking-service-quarkus.jfr` — 558.735 bytes, 2 s)

| Indicador (`jfr view` / `jfr summary`) | Valor Medido |
|---|---|
| Carga de CPU JVM (`User` / `System`) | `0,00%` User / `6,08%` System (Máquina total: `37,91%`) |
| Pausas de GC (`jdk.GarbageCollection`) | `1` pausa (acionada por `jdk.SystemGC` do teste), `60,3 ms` (min/mediana/max/P99) |
| Threads (`jdk.JavaThreadStatistics` em `13:49:24`) | `59` ativas, `40` daemon, pico de `189` (`261` acumuladas) |
| Contenção de monitores (`jdk.JavaMonitorEnter` / `Inflate`) | `0` eventos de contenção |
| Outros eventos de runtime capturados | `90` `ObjectAllocationSample`, `71` `NativeMethodSample`, `70` `OldObjectSample`, `41` `ThreadPark`, `15` `SocketRead`, `5` `Compilation`, `3` `Deoptimization`, `1` `JavaMonitorWait` |

**Hot Methods (`jfr view hot-methods`):**
- `io.prometheus.client.CollectorRegistry$MetricFamilySamplesEnumeration.hasMoreElements()` — `33,33%` (1 amostra)
- `io.netty.channel.AbstractChannelHandlerContext.invokeChannelActive()` — `33,33%` (1 amostra)
- `groovy.lang.MetaClassImpl.getNormalMethodWithCaching(...)` — `33,33%` (1 amostra, cliente RestAssured no mesmo processo de teste)

**Alocações por Classe (`jfr view allocation-by-class`):**
- `java.lang.invoke.MethodHandles$Lookup` — `92,36%` (geração dinâmica de *call sites* / proxies durante a janela inicial de testes)
- `byte[]` — `4,55%` (buffers I/O Netty/JSON)
- `io.netty.channel.AdaptiveRecvByteBufAllocator$HandleImpl` — `1,35%`
- `io.prometheus.client.Collector$MetricFamilySamples$Sample[]` — `0,24%`
- `sun.nio.ch.SocketChannelImpl` — `0,15%` | `java.lang.String` — `0,09%`

### 4.2 Gravação unitária com eventos customizados (`target/profiling/agencia-service-unit.jfr` — 125.265 bytes)

- **`com.alura.banking.AgenciaOperation`:** `81` eventos registrados (`5.193` bytes) cobrindo:
  - `operation = "cadastrar"` com `outcome = "SUCCESS"` e com `outcome = "ERROR"` (`errorType = "AgenciaNaoAtivaOuNaoEncontradaException"`).
  - `operation = "buscarPorId"` com `cacheHit = true` (hit em Redis) e `cacheHit = false` (miss + persistência no cache).
- **Telemetria da JVM associada:** `4` eventos `jdk.JavaThreadStatistics` e `2` eventos `jdk.GCHeapSummary`.

---

## 5. Diagnóstico de Gargalos e Insights Obtidos

1. **Zero contenção de locks no Event Loop reativo:**
   O contador `jdk.JavaMonitorEnter = 0` durante as 60 requisições simultâneas confirma que a arquitetura Mutiny + Netty/Vert.x não bloqueou threads com `synchronized` nem com I/O síncrono.
2. **Alocações em warm-up vs regime estacionário:**
   Em janelas curtas iniciais, `MethodHandles$Lookup` (`92,36%`) domina pela resolução de proxies e invocação dinâmica; em execuções de regime contínuo (`DurationSeconds >= 30`), observe `byte[]` e `String` — se crescerem de forma desproporcional, revise o nível de log (`DEBUG` em produção amplia alocação de strings JSON) e o reaproveitamento de `ObjectMapper`.
3. **Custo de scraping em `/metrics`:**
   `CollectorRegistry$MetricFamilySamplesEnumeration` figurou entre os hot methods durante rajadas no endpoint `/metrics`. Em produção, configure o intervalo de scrape do Prometheus (`scrape_interval: 15s` já configurado em [`prometheus.yml`](../prometheus.yml)) para não competir por CPU com rotas de negócio.
4. **Acompanhamento de GC e pausas:**
   A única pausa registrada (`60,3 ms`) decorreu do `System.gc()` explícito do teste. Em produção, monitore `jdk.GarbageCollection` (alvo < 20–50 ms para G1GC em workloads de baixa latência) e `jdk.ObjectAllocationOutsideTLAB` caso objetos grandes de payload Avro/JSON passem a ser alocados fora do TLAB.
