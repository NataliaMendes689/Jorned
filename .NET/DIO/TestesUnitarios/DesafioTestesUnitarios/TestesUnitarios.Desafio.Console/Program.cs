using TestesUnitarios.Desafio.Console.Services;

var lista = new ValidacoesLista();
var texto = new ValidacoesString();
var numeros = new List<int> { 5, -1, -8, 9 };

Console.WriteLine($"Sem negativos: {string.Join(", ", lista.RemoverNumerosNegativos(numeros))}");
Console.WriteLine($"Contém 9: {lista.ListaContemDeterminadoNumero(numeros, 9)}");
Console.WriteLine($"Multiplicado por 2: {string.Join(", ", lista.MultiplicarNumerosLista(numeros, 2))}");
Console.WriteLine($"Maior: {lista.RetornarMaiorNumeroLista(numeros)} | Menor: {lista.RetornarMenorNumeroLista(numeros)}");
Console.WriteLine($"Caracteres de Matrix: {texto.RetornarQuantidadeCaracteres("Matrix")}");
Console.WriteLine($"Termina com procurado: {texto.TextoTerminaCom("Começo, meio e fim do texto procurado", "procurado")}");
