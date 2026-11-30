namespace FilmesAnalytics.Domain;

/// <summary>Linha das consultas 1 (nome e ano do filme).</summary>
public sealed record FilmeAno(string Nome, int Ano);

/// <summary>Linha das consultas 2 a 6 (nome, ano e duração em minutos).</summary>
public sealed record Filme(string Nome, int Ano, int Duracao);

/// <summary>Linha da consulta 7 (quantidade de filmes lançados no ano).</summary>
public sealed record QuantidadePorAno(int Ano, int Quantidade);

/// <summary>Linha das consultas 8 e 9 (ator ou atriz; <c>Genero</c> é "M" ou "F").</summary>
public sealed record Ator(int Id, string PrimeiroNome, string UltimoNome, string Genero);

/// <summary>Linha das consultas 10 e 11 (filme e gênero cinematográfico).</summary>
public sealed record FilmeGenero(string Nome, string Genero);

/// <summary>Linha da consulta 12 (filme, ator e papel interpretado).</summary>
public sealed record FilmeElenco(string Nome, string PrimeiroNome, string UltimoNome, string Papel);

/// <summary>Posição do filme por duração dentro do ano de lançamento (DENSE_RANK).</summary>
public sealed record RankingDuracao(int Ano, string Nome, int Duracao, long Posicao);

/// <summary>Quantidade de filmes distintos em que o ator atuou.</summary>
public sealed record AtorFilmes(string PrimeiroNome, string UltimoNome, int QuantidadeFilmes);

/// <summary>Participação de um gênero no total de vínculos filme-gênero, em percentual.</summary>
public sealed record ParticipacaoGenero(string Genero, int QuantidadeFilmes, decimal Percentual);

/// <summary>Estatísticas de duração agregadas por década de lançamento.</summary>
public sealed record DuracaoPorDecada(int Decada, int Quantidade, decimal DuracaoMedia, int MenorDuracao, int MaiorDuracao);

/// <summary>Filme sem nenhum gênero associado (verificação de qualidade de dados).</summary>
public sealed record FilmeSemGenero(int Id, string Nome, int Ano);
