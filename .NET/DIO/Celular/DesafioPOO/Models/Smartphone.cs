namespace DesafioPOO.Models;

/// <summary>
/// Abstração de um celular. Ligar e receber ligação são comuns a todas as marcas;
/// a instalação de aplicativos é específica de cada plataforma.
/// </summary>
public abstract class Smartphone
{
    public string Numero { get; }
    public string Modelo { get; }
    public string IMEI { get; }
    public int Memoria { get; }

    protected Smartphone(string numero, string modelo, string imei, int memoria)
    {
        Numero = numero;
        Modelo = modelo;
        IMEI = imei;
        Memoria = memoria;
    }

    public void Ligar()
    {
        Console.WriteLine("Ligando...");
    }

    public void ReceberLigacao()
    {
        Console.WriteLine("Recebendo ligação...");
    }

    public abstract void InstalarAplicativo(string nomeApp);
}
