namespace PetShop.Modelos;

class Pet
{
    private List<Consulta> consultas = new List<Consulta>();

    public string Nome { get; set; }
    public string Especie { get; set; }
    public int Idade { get; set; }
    public Dono? Dono { get; private set; }
    public IReadOnlyList<Consulta> Consultas => consultas;

    public Pet(string nome, string especie, int idade)
    {
        Nome = nome;
        Especie = especie;
        Idade = idade;
    }

    public void DefinirDono(Dono dono)
    {
        if (Dono == dono)
        {
            return;
        }

        Dono = dono;
        dono.AdicionarPet(this);
    }

    public void AdicionarConsulta(Consulta consulta)
    {
        consultas.Add(consulta);
    }

    public void ExibirInformacoes()
    {
        Console.WriteLine($"{Nome} ({Especie}, {Idade} anos) - dono: {Dono?.Nome}");

        foreach (Consulta consulta in consultas)
        {
            consulta.ExibirInformacoes();
        }
    }
}
