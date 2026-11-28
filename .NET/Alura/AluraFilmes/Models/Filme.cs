namespace Alura.Filmes.Models;

class Filme
{
    private List<Artista> elenco = new List<Artista>();

    public string Titulo { get; set; }
    public int DuracaoEmMinutos { get; set; }
    public IReadOnlyList<Artista> Elenco => elenco;

    public Filme(string titulo, int duracaoEmMinutos)
    {
        Titulo = titulo;
        DuracaoEmMinutos = duracaoEmMinutos;
    }

    public void AdicionarArtista(Artista artista)
    {
        if (elenco.Contains(artista))
        {
            return;
        }

        elenco.Add(artista);
        artista.AdicionarFilme(this);
    }

    public void ExibirInformacoes()
    {
        Console.WriteLine($"{Titulo} - {DuracaoEmMinutos} min");

        if (elenco.Count == 0)
        {
            Console.WriteLine("  elenco não informado");
            return;
        }

        foreach (Artista artista in elenco)
        {
            Console.WriteLine($"  - {artista.Nome} ({artista.Idade} anos)");
        }
    }
}
