#:package Azure.Data.Tables@12.13.0

using Azure.Data.Tables;

// Lista os logs gravados na Azure Table (Azurite local por padrão).
var connectionString = args.Length > 0
    ? args[0]
    : "DefaultEndpointsProtocol=http;AccountName=devstoreaccount1;AccountKey=Eby8vdM02xNOcqFlqUwJPLlmEtlCDXJ1OUzFT50uSRZ6IFsuFq2UVErCz4I6tq/K1SZFPTOtr/KBHBeksoGMGw==;TableEndpoint=http://127.0.0.1:10012/devstoreaccount1;";

var table = new TableClient(connectionString, "FuncionarioLog");
var logs = table.Query<TableEntity>().OrderBy(e => e.Timestamp).ToList();

foreach (var log in logs)
    Console.WriteLine($"{log.Timestamp:O} | {log.GetString("TipoAcao"),-11} | PK={log.PartitionKey} | Id={log.GetInt32("Id")} | Nome={log.GetString("Nome")}");

Console.WriteLine($"Total de logs: {logs.Count}");
