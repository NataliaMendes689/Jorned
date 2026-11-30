-- V003: indices de apoio as consultas (idempotente). Justificativas no README.
SET NOCOUNT ON;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_Filmes_Ano' AND object_id = OBJECT_ID(N'dbo.Filmes'))
    CREATE NONCLUSTERED INDEX IX_Filmes_Ano ON dbo.Filmes (Ano) INCLUDE (Nome, Duracao);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_Filmes_Duracao' AND object_id = OBJECT_ID(N'dbo.Filmes'))
    CREATE NONCLUSTERED INDEX IX_Filmes_Duracao ON dbo.Filmes (Duracao) INCLUDE (Nome, Ano);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_Atores_Genero' AND object_id = OBJECT_ID(N'dbo.Atores'))
    CREATE NONCLUSTERED INDEX IX_Atores_Genero ON dbo.Atores (Genero) INCLUDE (PrimeiroNome, UltimoNome);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_ElencoFilme_IdFilme' AND object_id = OBJECT_ID(N'dbo.ElencoFilme'))
    CREATE NONCLUSTERED INDEX IX_ElencoFilme_IdFilme ON dbo.ElencoFilme (IdFilme) INCLUDE (IdAtor, Papel);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_FilmesGenero_IdGenero' AND object_id = OBJECT_ID(N'dbo.FilmesGenero'))
    CREATE NONCLUSTERED INDEX IX_FilmesGenero_IdGenero ON dbo.FilmesGenero (IdGenero) INCLUDE (IdFilme);
GO
