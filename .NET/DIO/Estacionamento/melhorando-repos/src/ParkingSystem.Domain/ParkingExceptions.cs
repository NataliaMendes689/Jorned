namespace ParkingSystem.Domain;

public sealed class ParkingFullException : InvalidOperationException
{
    public ParkingFullException(int capacity)
        : base($"Estacionamento lotado (capacidade maxima de {capacity} vagas atingida).")
    {
    }
}

public sealed class VehicleAlreadyParkedException : InvalidOperationException
{
    public VehicleAlreadyParkedException(LicensePlate plate)
        : base($"O veiculo com placa {plate.ToFormattedString()} ja esta estacionado.")
    {
    }
}

public sealed class VehicleNotFoundException : KeyNotFoundException
{
    public VehicleNotFoundException(LicensePlate plate)
        : base($"Veiculo com placa {plate.ToFormattedString()} nao encontrado no patio.")
    {
    }
}
