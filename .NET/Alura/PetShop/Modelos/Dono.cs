namespace PetShop.Modelos;

class Dono
{
    private List<Pet> pets = new List<Pet>();

    public string Nome { get; set; }
    public string Telefone { get; set; }
    public IReadOnlyList<Pet> Pets => pets;

    public Dono(string nome, string telefone)
    {
        Nome = nome;
        Telefone = telefone;
    }

    public void AdicionarPet(Pet pet)
    {
        if (pets.Contains(pet))
        {
            return;
        }

        pets.Add(pet);
        pet.DefinirDono(this);
    }
}
