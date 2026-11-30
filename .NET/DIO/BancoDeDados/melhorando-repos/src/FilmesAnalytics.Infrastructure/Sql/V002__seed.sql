-- V002: carga idempotente dos dados oficiais do desafio (cada tabela so e populada quando vazia).
SET NOCOUNT ON;
GO
IF NOT EXISTS (SELECT 1 FROM dbo.Generos)
BEGIN
    SET IDENTITY_INSERT dbo.Generos ON;
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (1, N'Ação');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (2, N'Aventura');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (3, N'Animação');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (4, N'Biografia');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (5, N'Comédia');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (6, N'Crime');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (7, N'Drama');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (8, N'Horror');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (9, N'Musical');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (10, N'Mistério');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (11, N'Romance');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (12, N'Suspense');
    INSERT INTO dbo.Generos ([Id], [Genero]) VALUES (13, N'Guerra');
    SET IDENTITY_INSERT dbo.Generos OFF;
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.Atores)
BEGIN
    SET IDENTITY_INSERT dbo.Atores ON;
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (1, N'James', N'Stewart', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (2, N'Deborah', N'Kerr', N'F');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (3, N'Peter', N'OToole', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (4, N'Robert', N'DeNiro', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (6, N'Harrison', N'Ford', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (7, N'Stephen', N'Baldwin', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (8, N'Jack', N'Nicholson', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (9, N'Mark', N'Wahlberg', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (10, N'Woody', N'Allen', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (11, N'Claire', N'Danes', N'F');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (12, N'Tim', N'Robbins', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (13, N'Kevin', N'Spacey', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (14, N'Kate', N'Winslet', N'F');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (15, N'Robin', N'Williams', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (16, N'Jon', N'Voight', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (17, N'Ewan', N'McGregor', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (18, N'Christian', N'Bale', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (19, N'Maggie', N'Gyllenhaal', N'F');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (20, N'Dev', N'Patel', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (21, N'Sigourney', N'Weaver', N'F');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (22, N'David', N'Aston', N'M');
    INSERT INTO dbo.Atores ([Id], [PrimeiroNome], [UltimoNome], [Genero]) VALUES (23, N'Ali', N'Astin', N'F');
    SET IDENTITY_INSERT dbo.Atores OFF;
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.Filmes)
BEGIN
    SET IDENTITY_INSERT dbo.Filmes ON;
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (1, N'Um Corpo que Cai', 1958, 128);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (2, N'Os Inocentes', 1961, 100);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (3, N'Lawrence da Arábia', 1962, 216);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (4, N'O Franco Atirador', 1978, 183);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (5, N'Amadeus', 1984, 160);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (6, N'Blade Runner', 1982, 117);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (7, N'De Olhos Bem Fechados', 1999, 159);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (8, N'Os Suspeitos', 1995, 106);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (9, N'Chinatown', 1974, 130);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (10, N'Boogie Nights - Prazer Sem Limites', 1997, 155);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (11, N'Noivo Neurótico, Noiva Nervosa', 1977, 93);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (12, N'Princesa Mononoke', 1997, 134);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (13, N'Um Sonho de Liberdade', 1994, 142);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (14, N'Beleza Americana', 1999, 122);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (15, N'Titanic', 1997, 194);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (16, N'Gênio Indomável', 1997, 126);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (17, N'Amargo pesadelo', 1972, 109);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (18, N'Trainspotting - Sem Limites', 1996, 94);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (19, N'O Grande Truque', 2006, 130);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (20, N'Donnie Darko', 2001, 113);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (21, N'Quem Quer Ser um Milionário?', 2008, 120);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (22, N'Aliens, O Resgate', 1986, 137);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (23, N'Uma Vida sem Limites', 2004, 118);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (24, N'Avatar', 2009, 162);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (25, N'Coração Valente', 1995, 178);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (26, N'Os Sete Samurais', 1954, 207);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (27, N'A Viagem de Chihiro', 2001, 125);
    INSERT INTO dbo.Filmes ([Id], [Nome], [Ano], [Duracao]) VALUES (28, N'De Volta para o Futuro', 1985, 116);
    SET IDENTITY_INSERT dbo.Filmes OFF;
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.FilmesGenero)
BEGIN
    SET IDENTITY_INSERT dbo.FilmesGenero ON;
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (1, 1, 22);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (2, 2, 17);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (3, 2, 3);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (4, 3, 12);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (5, 5, 11);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (6, 6, 8);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (7, 6, 13);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (8, 7, 26);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (9, 7, 28);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (10, 7, 18);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (11, 7, 21);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (12, 8, 2);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (13, 9, 23);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (14, 10, 7);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (15, 10, 27);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (16, 10, 1);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (17, 11, 14);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (18, 12, 6);
    INSERT INTO dbo.FilmesGenero ([Id], [IdGenero], [IdFilme]) VALUES (19, 13, 4);
    SET IDENTITY_INSERT dbo.FilmesGenero OFF;
END
GO
IF NOT EXISTS (SELECT 1 FROM dbo.ElencoFilme)
BEGIN
    SET IDENTITY_INSERT dbo.ElencoFilme ON;
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (1, 1, 1, N'John Scottie Ferguson');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (2, 2, 2, N'Miss Giddens');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (3, 3, 3, N'T.E. Lawrence');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (4, 4, 4, N'Michael');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (5, 6, 6, N'Rick Deckard');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (6, 7, 8, N'McManus');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (7, 9, 10, N'Eddie Adams');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (8, 10, 11, N'Alvy Singer');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (9, 11, 12, N'San');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (10, 12, 13, N'Andy Dufresne');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (11, 13, 14, N'Lester Burnham');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (12, 14, 15, N'Rose DeWitt Bukater');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (13, 15, 16, N'Sean Maguire');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (14, 16, 17, N'Ed');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (15, 17, 18, N'Renton');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (16, 19, 20, N'Elizabeth Darko');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (17, 20, 21, N'Older Jamal');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (18, 21, 22, N'Ripley');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (19, 13, 23, N'Bobby Darin');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (20, 8, 9, N'J.J. Gittes');
    INSERT INTO dbo.ElencoFilme ([Id], [IdAtor], [IdFilme], [Papel]) VALUES (21, 18, 19, N'Alfred Borden');
    SET IDENTITY_INSERT dbo.ElencoFilme OFF;
END
GO
