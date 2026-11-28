# Profiling em Cenários de Pico

Para investigar alocações de memória, contencão de threads e pontos quentes de CPU durante os testes de carga:

## 1. Java Flight Recorder (JFR) com o script incluído

Com a API em execução e o teste `k6` rodando:

```powershell
.\profiling\profile-jfr.ps1 -DurationSeconds 30
```

O script localiza o PID da JVM com `jcmd`, grava 30 segundos com o perfil `profile` e imprime:
- `jfr summary` (eventos capturados)
- `jfr view hot-methods` (métodos com maior uso de CPU)
- `jfr view allocation-by-class` (classes que mais alocam memória)

O arquivo `.jfr` gerado também pode ser aberto no **JDK Mission Control (JMC)** ou **VisualVM** para análise de flame graphs, GC e lock contention.

## 2. Correlação com Observabilidade

1. Identifique picos de latência em `reservas_operacao_latencia_seconds` (`/actuator/prometheus`).
2. Verifique a taxa de acerto em `GET /api/v1/observabilidade/cache` (`reserva_salas_cache_gets_total`).
3. Abra o **Jaeger** (`http://localhost:16686`) para isolar o span mais lento entre `sugestao-horarios-service` e `reserva-salas`.
4. Use o JFR para confirmar se o gargalo está em serialização JSON, pool JDBC (`jpa-blocking`) ou consultas JPA.
