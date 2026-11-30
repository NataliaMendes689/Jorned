namespace PhoneFleet.Domain;

/// <summary>Base de todas as violações de regra de negócio do domínio.</summary>
public abstract class PhoneDomainException(string message) : Exception(message);

public sealed class InvalidImeiException(string value)
    : PhoneDomainException($"IMEI invalido: '{value}'. Informe 15 digitos com digito verificador de Luhn valido.");

public sealed class InvalidPhoneNumberException(string value)
    : PhoneDomainException($"Numero de telefone invalido: '{value}'. Use DDD + 8 ou 9 digitos.");

public sealed class InvalidCallTransitionException(CallState current, string action)
    : PhoneDomainException($"Transicao invalida: nao e possivel executar '{action}' no estado {current}.");

public sealed class UnsupportedPlatformException(string appName, AppPlatform appPlatform, string storeName)
    : PhoneDomainException($"O aplicativo '{appName}' ({appPlatform}) nao e suportado pela loja {storeName}.");

public sealed class AppAlreadyInstalledException(string appName)
    : PhoneDomainException($"O aplicativo '{appName}' ja esta instalado.");

public sealed class AppNotInstalledException(string appName)
    : PhoneDomainException($"O aplicativo '{appName}' nao esta instalado.");

public sealed class AppRejectedByStoreException(string appName, string reason)
    : PhoneDomainException($"A loja recusou '{appName}': {reason}");

public sealed class InsufficientStorageException(string appName, int requiredMb, int freeMb)
    : PhoneDomainException($"Armazenamento insuficiente para '{appName}': necessario {requiredMb} MB, livre {freeMb} MB.");

public sealed class UnknownBrandException(string brand)
    : PhoneDomainException($"Marca desconhecida: '{brand}'.");

public sealed class DuplicatePhoneException(Imei imei)
    : PhoneDomainException($"Ja existe um aparelho cadastrado com o IMEI {imei}.");

public sealed class PhoneNotFoundException(Imei imei)
    : PhoneDomainException($"Aparelho com IMEI {imei} nao encontrado.");
