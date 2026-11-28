namespace Alura.Filmes.Models;

class Artista
{
    private List<Filme> filmes = new List<Filme>();

    public string Nome { get; set; }
    public int Idade { get; set; }
    public IReadOnlyList<Filme> Filmes => filmes;

    public Artista(string nome, int idade)
    {
        Nome = nome;
        Idade = idade;
    }

    public void AdicionarFilme(Filme filme)
    {
        if (filmes.Contains(filme))
        {
            return;
        }

        filmes.Add(filme);
        filme.AdicionarArtista(this);
    }

    public void ExibirInformacoes()
    {
        Console.WriteLine($"{Nome}, {Idade} anos");

        foreach (Filme filme in filmes)
        {
            Console.WriteLine($"  atuou em {filme.Titulo}");
        }
    }
}
