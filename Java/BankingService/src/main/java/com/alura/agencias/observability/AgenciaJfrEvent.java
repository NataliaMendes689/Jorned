package com.alura.agencias.observability;

import jdk.jfr.Category;
import jdk.jfr.Description;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

@Name("com.alura.banking.AgenciaOperation")
@Label("Agencia Operation")
@Category({"BankingService", "Business"})
@Description("Evento JFR para monitoramento de operacoes reativas, cache hit e latencia no BankingService")
@StackTrace(false)
public class AgenciaJfrEvent extends Event {

    @Label("Operacao")
    public String operation;

    @Label("CNPJ")
    public String cnpj;

    @Label("Agencia ID")
    public long agenciaId;

    @Label("Cache Hit")
    public boolean cacheHit;

    @Label("Resultado")
    public String outcome;

    @Label("Tipo de Erro")
    public String errorType;

    @Label("Thread")
    public String threadName;

    public void finish(String defaultOutcome) {
        if (this.outcome == null) {
            this.outcome = defaultOutcome;
        }
        this.threadName = Thread.currentThread().getName();
        end();
        commit();
    }
}
