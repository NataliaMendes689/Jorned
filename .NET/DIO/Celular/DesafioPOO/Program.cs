using System.Text;
using DesafioPOO.Models;

Console.OutputEncoding = Encoding.UTF8;

Nokia nokia = new(numero: "11999990001", modelo: "G42", imei: "356938035643809", memoria: 128);
Iphone iphone = new(numero: "11999990002", modelo: "15 Pro", imei: "490154203237518", memoria: 256);

List<Smartphone> aparelhos = [nokia, iphone];

foreach (Smartphone aparelho in aparelhos)
{
    Console.WriteLine($"--- {aparelho.GetType().Name} {aparelho.Modelo} | Número {aparelho.Numero} | IMEI {aparelho.IMEI} | {aparelho.Memoria} GB ---");
    aparelho.Ligar();
    aparelho.ReceberLigacao();
    aparelho.InstalarAplicativo("WhatsApp");
    Console.WriteLine();
}
