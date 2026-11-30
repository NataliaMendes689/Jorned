using System.Globalization;
using Microsoft.Data.SqlClient;
using Xunit;

namespace FilmesAnalytics.Tests;

/// <summary>
/// Executa os 12 arquivos SQL da primeira entrega sobre o banco criado pelo script oficial e compara
/// colunas e linhas com o resultado esperado das imagens do desafio (linhas fora do recorte das imagens
/// foram confirmadas executando a consulta no SQL Server 2022).
/// </summary>
[Collection(SqlServerCollection.Nome)]
public sealed class ConsultasOficiaisTests(SqlServerFixture fixture)
{
    /// <summary>Arquivo, colunas e linhas esperadas (células separadas por "|").</summary>
    public static TheoryData<string, string, string[]> Casos => new()
    {
        {
            "01-nome-ano.sql", "Nome|Ano",
            [
                "Um Corpo que Cai|1958", "Os Inocentes|1961", "Lawrence da Arábia|1962", "O Franco Atirador|1978",
                "Amadeus|1984", "Blade Runner|1982", "De Olhos Bem Fechados|1999", "Os Suspeitos|1995", "Chinatown|1974",
                "Boogie Nights - Prazer Sem Limites|1997", "Noivo Neurótico, Noiva Nervosa|1977", "Princesa Mononoke|1997",
                "Um Sonho de Liberdade|1994", "Beleza Americana|1999", "Titanic|1997", "Gênio Indomável|1997",
                "Amargo pesadelo|1972", "Trainspotting - Sem Limites|1996", "O Grande Truque|2006", "Donnie Darko|2001",
                "Quem Quer Ser um Milionário?|2008", "Aliens, O Resgate|1986", "Uma Vida sem Limites|2004", "Avatar|2009",
                "Coração Valente|1995", "Os Sete Samurais|1954", "A Viagem de Chihiro|2001", "De Volta para o Futuro|1985",
            ]
        },
        {
            "02-nome-ano-ordenado-por-ano.sql", "Nome|Ano|Duracao",
            [
                "Os Sete Samurais|1954|207", "Um Corpo que Cai|1958|128", "Os Inocentes|1961|100", "Lawrence da Arábia|1962|216",
                "Amargo pesadelo|1972|109", "Chinatown|1974|130", "Noivo Neurótico, Noiva Nervosa|1977|93",
                "O Franco Atirador|1978|183", "Blade Runner|1982|117", "Amadeus|1984|160", "De Volta para o Futuro|1985|116",
                "Aliens, O Resgate|1986|137", "Um Sonho de Liberdade|1994|142", "Os Suspeitos|1995|106",
                "Coração Valente|1995|178", "Trainspotting - Sem Limites|1996|94", "Titanic|1997|194",
                "Gênio Indomável|1997|126", "Princesa Mononoke|1997|134", "Boogie Nights - Prazer Sem Limites|1997|155",
                "De Olhos Bem Fechados|1999|159", "Beleza Americana|1999|122", "A Viagem de Chihiro|2001|125",
                "Donnie Darko|2001|113", "Uma Vida sem Limites|2004|118", "O Grande Truque|2006|130",
                "Quem Quer Ser um Milionário?|2008|120", "Avatar|2009|162",
            ]
        },
        { "03-de-volta-para-o-futuro.sql", "Nome|Ano|Duracao", ["De Volta para o Futuro|1985|116"] },
        {
            "04-lancados-em-1997.sql", "Nome|Ano|Duracao",
            ["Boogie Nights - Prazer Sem Limites|1997|155", "Princesa Mononoke|1997|134", "Titanic|1997|194", "Gênio Indomável|1997|126"]
        },
        {
            "05-lancados-apos-2000.sql", "Nome|Ano|Duracao",
            [
                "O Grande Truque|2006|130", "Donnie Darko|2001|113", "Quem Quer Ser um Milionário?|2008|120",
                "Uma Vida sem Limites|2004|118", "Avatar|2009|162", "A Viagem de Chihiro|2001|125",
            ]
        },
        {
            "06-duracao-entre-100-e-150.sql", "Nome|Ano|Duracao",
            [
                "Os Suspeitos|1995|106", "Amargo pesadelo|1972|109", "Donnie Darko|2001|113", "De Volta para o Futuro|1985|116",
                "Blade Runner|1982|117", "Uma Vida sem Limites|2004|118", "Quem Quer Ser um Milionário?|2008|120",
                "Beleza Americana|1999|122", "A Viagem de Chihiro|2001|125", "Gênio Indomável|1997|126",
                "Um Corpo que Cai|1958|128", "Chinatown|1974|130", "O Grande Truque|2006|130", "Princesa Mononoke|1997|134",
                "Aliens, O Resgate|1986|137", "Um Sonho de Liberdade|1994|142",
            ]
        },
        {
            "07-quantidade-por-ano.sql", "Ano|Quantidade",
            [
                "1997|4", "1999|2", "2001|2", "1995|2", "1996|1", "2004|1", "2006|1", "2008|1", "2009|1", "1954|1", "1958|1",
                "1961|1", "1962|1", "1972|1", "1974|1", "1977|1", "1978|1", "1982|1", "1984|1", "1985|1", "1986|1", "1994|1",
            ]
        },
        {
            "08-atores-masculinos.sql", "Id|PrimeiroNome|UltimoNome|Genero",
            [
                "1|James|Stewart|M", "3|Peter|OToole|M", "4|Robert|DeNiro|M", "6|Harrison|Ford|M", "7|Stephen|Baldwin|M",
                "8|Jack|Nicholson|M", "9|Mark|Wahlberg|M", "10|Woody|Allen|M", "12|Tim|Robbins|M", "13|Kevin|Spacey|M",
                "15|Robin|Williams|M", "16|Jon|Voight|M", "17|Ewan|McGregor|M", "18|Christian|Bale|M", "20|Dev|Patel|M",
                "22|David|Aston|M",
            ]
        },
        {
            "09-atrizes-por-primeiro-nome.sql", "Id|PrimeiroNome|UltimoNome|Genero",
            [
                "23|Ali|Astin|F", "11|Claire|Danes|F", "2|Deborah|Kerr|F", "14|Kate|Winslet|F", "19|Maggie|Gyllenhaal|F",
                "21|Sigourney|Weaver|F",
            ]
        },
        {
            "10-filme-genero.sql", "Nome|Genero",
            [
                "Aliens, O Resgate|Ação", "Amargo pesadelo|Aventura", "Lawrence da Arábia|Aventura", "Princesa Mononoke|Animação",
                "Noivo Neurótico, Noiva Nervosa|Comédia", "Os Suspeitos|Crime", "Um Sonho de Liberdade|Crime",
                "Os Sete Samurais|Drama", "De Volta para o Futuro|Drama", "Trainspotting - Sem Limites|Drama",
                "Quem Quer Ser um Milionário?|Drama", "Os Inocentes|Horror", "Uma Vida sem Limites|Musical",
                "De Olhos Bem Fechados|Mistério", "A Viagem de Chihiro|Mistério", "Um Corpo que Cai|Mistério",
                "Beleza Americana|Romance", "Blade Runner|Suspense", "O Franco Atirador|Guerra",
            ]
        },
        {
            "11-filme-genero-misterio.sql", "Nome|Genero",
            ["De Olhos Bem Fechados|Mistério", "A Viagem de Chihiro|Mistério", "Um Corpo que Cai|Mistério"]
        },
        {
            "12-filme-atores-papel.sql", "Nome|PrimeiroNome|UltimoNome|Papel",
            [
                "Um Corpo que Cai|James|Stewart|John Scottie Ferguson", "Os Inocentes|Deborah|Kerr|Miss Giddens",
                "Lawrence da Arábia|Peter|OToole|T.E. Lawrence", "O Franco Atirador|Robert|DeNiro|Michael",
                "Blade Runner|Harrison|Ford|Rick Deckard", "Os Suspeitos|Stephen|Baldwin|McManus",
                "Boogie Nights - Prazer Sem Limites|Mark|Wahlberg|Eddie Adams", "Noivo Neurótico, Noiva Nervosa|Woody|Allen|Alvy Singer",
                "Princesa Mononoke|Claire|Danes|San", "Um Sonho de Liberdade|Tim|Robbins|Andy Dufresne",
                "Beleza Americana|Kevin|Spacey|Lester Burnham", "Titanic|Kate|Winslet|Rose DeWitt Bukater",
                "Gênio Indomável|Robin|Williams|Sean Maguire", "Amargo pesadelo|Jon|Voight|Ed",
                "Trainspotting - Sem Limites|Ewan|McGregor|Renton", "Donnie Darko|Maggie|Gyllenhaal|Elizabeth Darko",
                "Quem Quer Ser um Milionário?|Dev|Patel|Older Jamal", "Aliens, O Resgate|Sigourney|Weaver|Ripley",
                "Uma Vida sem Limites|Kevin|Spacey|Bobby Darin", "Chinatown|Jack|Nicholson|J.J. Gittes",
                "O Grande Truque|Christian|Bale|Alfred Borden",
            ]
        },
    };

    /// <summary>Cada consulta da primeira entrega retorna exatamente as colunas e linhas esperadas.</summary>
    [Theory]
    [MemberData(nameof(Casos))]
    public async Task Consulta_da_primeira_entrega_retorna_o_resultado_esperado(string arquivo, string colunas, string[] linhas)
    {
        var sql = await File.ReadAllTextAsync(SqlServerFixture.ArquivoOficial("Consultas", arquivo));

        var (colunasObtidas, linhasObtidas) = await ExecutarAsync(fixture.ConexaoOficial, sql);

        Assert.Equal(colunas, colunasObtidas);
        Assert.Equal(linhas, linhasObtidas);
    }

    private static async Task<(string Colunas, string[] Linhas)> ExecutarAsync(string conexao, string sql)
    {
        await using var sqlConexao = new SqlConnection(conexao);
        await sqlConexao.OpenAsync();
        await using var comando = new SqlCommand(sql, sqlConexao);
        await using var leitor = await comando.ExecuteReaderAsync();

        var colunas = string.Join('|', Enumerable.Range(0, leitor.FieldCount).Select(leitor.GetName));
        var linhas = new List<string>();
        while (await leitor.ReadAsync())
        {
            linhas.Add(string.Join('|', Enumerable.Range(0, leitor.FieldCount)
                .Select(i => Convert.ToString(leitor.GetValue(i), CultureInfo.InvariantCulture))));
        }

        return (colunas, [.. linhas]);
    }
}
