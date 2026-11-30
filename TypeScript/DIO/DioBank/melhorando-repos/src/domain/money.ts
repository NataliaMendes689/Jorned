import { InvalidAmountError } from './errors.js';

const DECIMAL_PATTERN = /^(\d+)(?:\.(\d{1,2}))?$/;

/** Valor monetário imutável em centavos inteiros (nunca ponto flutuante). */
export class Money {
  static readonly ZERO = new Money(0);

  private constructor(readonly cents: number) {
    Object.freeze(this);
  }

  static fromCents(cents: number): Money {
    if (!Number.isSafeInteger(cents) || cents < 0) {
      throw new InvalidAmountError('Centavos devem ser um inteiro não negativo.');
    }
    return cents === 0 ? Money.ZERO : new Money(cents);
  }

  /** Converte texto decimal como "100" ou "10.50" sem passar por float. */
  static parse(value: string): Money {
    const match = DECIMAL_PATTERN.exec(value.trim());
    if (!match) {
      throw new InvalidAmountError();
    }
    const [, units = '0', fraction = ''] = match;
    return Money.fromCents(Number(units) * 100 + Number(fraction.padEnd(2, '0')));
  }

  /** Valor estritamente positivo, exigido em todas as operações. */
  static positive(value: string): Money {
    const money = Money.parse(value);
    if (money.isZero()) {
      throw new InvalidAmountError();
    }
    return money;
  }

  add(other: Money): Money {
    return Money.fromCents(this.cents + other.cents);
  }

  subtract(other: Money): Money {
    if (other.cents > this.cents) {
      throw new InvalidAmountError('Resultado monetário negativo.');
    }
    return Money.fromCents(this.cents - other.cents);
  }

  isZero(): boolean {
    return this.cents === 0;
  }

  greaterThan(other: Money): boolean {
    return this.cents > other.cents;
  }

  greaterThanOrEqual(other: Money): boolean {
    return this.cents >= other.cents;
  }

  equals(other: Money): boolean {
    return this.cents === other.cents;
  }

  toString(): string {
    const units = Math.trunc(this.cents / 100);
    const fraction = String(this.cents % 100).padStart(2, '0');
    return `${units}.${fraction}`;
  }

  toJSON(): string {
    return this.toString();
  }
}
