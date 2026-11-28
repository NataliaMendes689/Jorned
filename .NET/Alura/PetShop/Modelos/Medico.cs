namespace PetShop.Modelos;

class Medico
{
    public string Nome { get; set; }
    public string Crmv { get; set; }

    public Medico(string nome, string crmv)
    {
        Nome = nome;
        Crmv = crmv;
    }
}
