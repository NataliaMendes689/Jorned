namespace AgendaTarefas.Application;

/// <summary>A tarefa solicitada não existe.</summary>
public sealed class TaskNotFoundException(Guid id) : Exception($"Tarefa '{id}' não encontrada.")
{
    public Guid TaskId { get; } = id;
}

/// <summary>A versão informada em If-Match não corresponde à versão atual.</summary>
public sealed class PreconditionFailedException(Guid id)
    : Exception($"A tarefa '{id}' foi alterada desde a última leitura. Obtenha a versão atual e tente novamente.");

/// <summary>Outra requisição alterou a tarefa entre a leitura e a gravação.</summary>
public sealed class ConcurrencyConflictException(Exception? inner = null)
    : Exception("A tarefa foi alterada por outra requisição. Obtenha a versão atual e tente novamente.", inner);
