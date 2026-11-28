using Alura.Filmes.Models;

Filme senhorDosAneis = new Filme("O Senhor dos Anéis: A Sociedade do Anel", 178);
Filme interestelar = new Filme("Interestelar", 169);
Filme cidadeDeDeus = new Filme("Cidade de Deus", 130);
Filme parasita = new Filme("Parasita", 132);
Filme vingadoresUltimato = new Filme("Vingadores: Ultimato", 181);

List<Filme> favoritos = new List<Filme>
{
    senhorDosAneis,
    interestelar,
    cidadeDeDeus,
    parasita,
    vingadoresUltimato
};

Artista elijahWood = new Artista("Elijah Wood", 44);
Artista matthewMcConaughey = new Artista("Matthew McConaughey", 56);
Artista alexandreRodrigues = new Artista("Alexandre Rodrigues", 42);
Artista songKangHo = new Artista("Song Kang-ho", 58);
Artista robertDowneyJr = new Artista("Robert Downey Jr.", 61);

senhorDosAneis.AdicionarArtista(elijahWood);
interestelar.AdicionarArtista(matthewMcConaughey);
cidadeDeDeus.AdicionarArtista(alexandreRodrigues);
parasita.AdicionarArtista(songKangHo);
vingadoresUltimato.AdicionarArtista(robertDowneyJr);

robertDowneyJr.AdicionarFilme(interestelar);

Console.WriteLine("=== Meus 5 filmes favoritos ===");

foreach (Filme filme in favoritos)
{
    filme.ExibirInformacoes();
    Console.WriteLine();
}

Console.WriteLine("=== Artistas ===");
robertDowneyJr.ExibirInformacoes();
