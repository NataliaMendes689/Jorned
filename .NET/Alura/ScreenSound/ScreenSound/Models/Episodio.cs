class Episodio
{
    private List<string> convidados = new List<string>();

    public Episodio(int numero, string titulo, int duracao)
    {
        Numero = numero;
        Titulo = titulo;
        Duracao = duracao;
    }

    public int Numero { get; }
    public string Titulo { get; }

    public int Duracao { get; }

    public string Resumo { get; set; } = string.Empty;

    public IReadOnlyList<string> Convidados => convidados;

    public void AdicionarConvidado(string convidado)
    {
        if (string.IsNullOrWhiteSpace(convidado))
        {
            Console.WriteLine("Nome de convidado inválido.");
            return;
        }

        convidados.Add(convidado);
    }

    public string ListarConvidados()
    {
        if (convidados.Count == 0)
        {
            return "sem convidados";
        }

        return string.Join(", ", convidados);
    }

    public void ExibirDetalhes()
    {
        Console.WriteLine($"#{Numero} - {Titulo} ({Tempo.DeMinutos(Duracao)})");
        Console.WriteLine($"Convidados: {ListarConvidados()}");

        if (!string.IsNullOrWhiteSpace(Resumo))
        {
            Console.WriteLine($"Resumo: {Resumo}");
        }
    }
}
