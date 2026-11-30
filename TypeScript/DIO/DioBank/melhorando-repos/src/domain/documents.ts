import { InvalidDocumentError } from './errors.js';

const onlyDigits = (value: string): string => value.replace(/\D/g, '');

const allSameDigit = (digits: string): boolean => /^(\d)\1+$/.test(digits);

/** Dígito verificador módulo 11 usado por CPF e CNPJ. */
const checkDigit = (digits: string, weights: readonly number[]): number => {
  const sum = weights.reduce((acc, weight, index) => acc + Number(digits[index]) * weight, 0);
  const rest = sum % 11;
  return rest < 2 ? 0 : 11 - rest;
};

const CPF_WEIGHTS_1 = [10, 9, 8, 7, 6, 5, 4, 3, 2] as const;
const CPF_WEIGHTS_2 = [11, 10, 9, 8, 7, 6, 5, 4, 3, 2] as const;
const CNPJ_WEIGHTS_1 = [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2] as const;
const CNPJ_WEIGHTS_2 = [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2] as const;

/** CPF validado (11 dígitos e dígitos verificadores). */
export class Cpf {
  private constructor(readonly value: string) {
    Object.freeze(this);
  }

  static create(raw: string): Cpf {
    const digits = onlyDigits(raw);
    if (digits.length !== 11 || allSameDigit(digits)) {
      throw new InvalidDocumentError('CPF');
    }
    const d1 = checkDigit(digits, CPF_WEIGHTS_1);
    const d2 = checkDigit(digits, CPF_WEIGHTS_2);
    if (d1 !== Number(digits[9]) || d2 !== Number(digits[10])) {
      throw new InvalidDocumentError('CPF');
    }
    return new Cpf(digits);
  }

  formatted(): string {
    return this.value.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, '$1.$2.$3-$4');
  }
}

/** CNPJ validado (14 dígitos e dígitos verificadores). */
export class Cnpj {
  private constructor(readonly value: string) {
    Object.freeze(this);
  }

  static create(raw: string): Cnpj {
    const digits = onlyDigits(raw);
    if (digits.length !== 14 || allSameDigit(digits)) {
      throw new InvalidDocumentError('CNPJ');
    }
    const d1 = checkDigit(digits, CNPJ_WEIGHTS_1);
    const d2 = checkDigit(digits, CNPJ_WEIGHTS_2);
    if (d1 !== Number(digits[12]) || d2 !== Number(digits[13])) {
      throw new InvalidDocumentError('CNPJ');
    }
    return new Cnpj(digits);
  }

  formatted(): string {
    return this.value.replace(/(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})/, '$1.$2.$3/$4-$5');
  }
}
