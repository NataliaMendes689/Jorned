class Podcast
{
    private List<Episodio> episodios = new List<Episodio>();

    public Podcast(string nome, string host)
    {
        Nome = nome;
        Host = host;
    }

    public string Nome { get; }
    public string Host { get; }

    public int TotalDeEpisodios => episodios.Count;
    public int DuracaoTotal => episodios.Sum(e => e.Duracao);

    public void AdicionarEpisodio(Episodio episodio)
    {
        episodios.Add(episodio);
    }

    public void ExibirDetalhes()
    {
        Console.WriteLine($"Podcast: {Nome}");
        Console.WriteLine($"Host: {Host}");
        Console.WriteLine($"{TotalDeEpisodios} episódio(s), {Tempo.DeMinutos(DuracaoTotal)} no total\n");

        if (TotalDeEpisodios == 0)
        {
            Console.WriteLine("Nenhum episódio publicado ainda.");
            return;
        }

        foreach (Episodio episodio in episodios.OrderBy(e => e.Numero))
        {
            episodio.ExibirDetalhes();
            Console.WriteLine();
        }
    }
}
