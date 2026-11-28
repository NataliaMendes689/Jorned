using PetShop.Modelos;

Dono maria = new Dono("Maria", "11999990000");
Pet rex = new Pet("Rex", "Cachorro", 3);
Pet frajola = new Pet("Frajola", "Gato", 5);

maria.AdicionarPet(rex);
maria.AdicionarPet(frajola);

Medico doutorCarlos = new Medico("Carlos", "CRMV-SP 12345");

Consulta consultaRex = new Consulta(new DateTime(2026, 9, 10), rex, doutorCarlos, "Vacinação em dia");

rex.ExibirInformacoes();
frajola.ExibirInformacoes();
