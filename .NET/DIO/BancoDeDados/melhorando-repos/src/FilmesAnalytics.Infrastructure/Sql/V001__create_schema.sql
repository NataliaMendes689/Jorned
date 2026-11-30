-- V001: estrutura do banco Filmes (idempotente), com os mesmos tipos do script oficial e chaves estrangeiras nomeadas.
SET NOCOUNT ON;
GO
IF OBJECT_ID(N'dbo.Atores', N'U') IS NULL
CREATE TABLE dbo.Atores (
    Id           INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_Atores PRIMARY KEY CLUSTERED,
    PrimeiroNome VARCHAR(20) NULL,
    UltimoNome   VARCHAR(20) NULL,
    Genero       VARCHAR(1)  NULL
);
GO
IF OBJECT_ID(N'dbo.Filmes', N'U') IS NULL
CREATE TABLE dbo.Filmes (
    Id      INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_Filmes PRIMARY KEY CLUSTERED,
    Nome    VARCHAR(50) NULL,
    Ano     INT NULL,
    Duracao INT NULL
);
GO
IF OBJECT_ID(N'dbo.Generos', N'U') IS NULL
CREATE TABLE dbo.Generos (
    Id     INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_Generos PRIMARY KEY CLUSTERED,
    Genero VARCHAR(20) NULL
);
GO
IF OBJECT_ID(N'dbo.ElencoFilme', N'U') IS NULL
CREATE TABLE dbo.ElencoFilme (
    Id      INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_ElencoFilme PRIMARY KEY CLUSTERED,
    IdAtor  INT NOT NULL CONSTRAINT FK_ElencoFilme_Atores REFERENCES dbo.Atores (Id),
    IdFilme INT NULL CONSTRAINT FK_ElencoFilme_Filmes REFERENCES dbo.Filmes (Id),
    Papel   VARCHAR(30) NULL
);
GO
IF OBJECT_ID(N'dbo.FilmesGenero', N'U') IS NULL
CREATE TABLE dbo.FilmesGenero (
    Id       INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_FilmesGenero PRIMARY KEY CLUSTERED,
    IdGenero INT NULL CONSTRAINT FK_FilmesGenero_Generos REFERENCES dbo.Generos (Id),
    IdFilme  INT NULL CONSTRAINT FK_FilmesGenero_Filmes REFERENCES dbo.Filmes (Id)
);
GO
