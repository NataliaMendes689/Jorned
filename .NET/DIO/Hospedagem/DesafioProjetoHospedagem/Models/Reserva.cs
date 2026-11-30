namespace DesafioProjetoHospedagem.Models;

public class Reserva
{
    public List<Pessoa> Hospedes { get; set; } = [];
    public Suite? Suite { get; set; }
    public int DiasReservados { get; set; }

    public Reserva() { }

    public Reserva(int diasReservados)
    {
        DiasReservados = diasReservados;
    }

    public void CadastrarHospedes(List<Pessoa> hospedes)
    {
        ArgumentNullException.ThrowIfNull(hospedes);

        if (Suite is null)
        {
            throw new InvalidOperationException("É necessário cadastrar uma suíte antes de cadastrar os hóspedes.");
        }

        if (Suite.Capacidade >= hospedes.Count)
        {
            Hospedes = hospedes;
        }
        else
        {
            throw new InvalidOperationException(
                $"A quantidade de hóspedes ({hospedes.Count}) excede a capacidade da suíte '{Suite.TipoSuite}' ({Suite.Capacidade}).");
        }
    }

    public void CadastrarSuite(Suite suite)
    {
        ArgumentNullException.ThrowIfNull(suite);
        Suite = suite;
    }

    public int ObterQuantidadeHospedes()
    {
        return Hospedes?.Count ?? 0;
    }

    public decimal CalcularValorDiaria()
    {
        if (Suite is null)
        {
            throw new InvalidOperationException("É necessário cadastrar uma suíte antes de calcular o valor da diária.");
        }

        if (DiasReservados < 0)
        {
            throw new ArgumentOutOfRangeException(nameof(DiasReservados), "A quantidade de dias reservados não pode ser negativa.");
        }

        decimal valor = DiasReservados * Suite.ValorDiaria;

        if (DiasReservados >= 10)
        {
            valor *= 0.90m;
        }

        return valor;
    }
}
