static class Tempo
{
    public static string DeSegundos(int segundos)
    {
        int minutos = segundos / 60;
        int resto = segundos % 60;

        return $"{minutos}min {resto:00}s";
    }

    public static string DeMinutos(int minutos)
    {
        if (minutos < 60)
        {
            return $"{minutos}min";
        }

        int horas = minutos / 60;
        int resto = minutos % 60;

        return $"{horas}h {resto:00}min";
    }
}
