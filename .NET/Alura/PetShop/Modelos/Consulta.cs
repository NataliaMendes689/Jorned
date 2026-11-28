namespace PetShop.Modelos;

class Consulta
{
    public DateTime Data { get; set; }
    public Pet Pet { get; set; }
    public Medico Medico { get; set; }
    public string Diagnostico { get; set; }

    public Consulta(DateTime data, Pet pet, Medico medico, string diagnostico)
    {
        Data = data;
        Pet = pet;
        Medico = medico;
        Diagnostico = diagnostico;
        pet.AdicionarConsulta(this);
    }

    public void ExibirInformacoes()
    {
        Console.WriteLine($"  consulta em {Data:dd/MM/yyyy} com {Medico.Nome} - {Diagnostico}");
    }
}
