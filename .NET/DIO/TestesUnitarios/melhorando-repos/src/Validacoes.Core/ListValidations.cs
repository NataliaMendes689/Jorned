namespace Validacoes.Core;

/// <summary>
/// Pure operations over integer sequences. Inputs are never mutated: every method
/// returns a new collection or a scalar, and null or empty inputs fail fast with a
/// documented exception instead of the generic LINQ "Sequence contains no elements".
/// </summary>
public static class ListValidations
{
    /// <summary>Returns the strictly positive numbers, preserving order. Zero is not positive and is removed.</summary>
    /// <exception cref="ArgumentNullException">When <paramref name="numbers"/> is null.</exception>
    public static IReadOnlyList<int> RemoveNegatives(IEnumerable<int> numbers)
    {
        ArgumentNullException.ThrowIfNull(numbers);
        return numbers.Where(n => n > 0).ToArray();
    }

    /// <summary>Returns the numbers that are zero or positive, preserving order.</summary>
    /// <exception cref="ArgumentNullException">When <paramref name="numbers"/> is null.</exception>
    public static IReadOnlyList<int> RemoveStrictlyNegatives(IEnumerable<int> numbers)
    {
        ArgumentNullException.ThrowIfNull(numbers);
        return numbers.Where(n => n >= 0).ToArray();
    }

    /// <summary>Tells whether <paramref name="value"/> occurs in the sequence.</summary>
    /// <exception cref="ArgumentNullException">When <paramref name="numbers"/> is null.</exception>
    public static bool Contains(IEnumerable<int> numbers, int value)
    {
        ArgumentNullException.ThrowIfNull(numbers);
        return numbers.Contains(value);
    }

    /// <summary>Multiplies every element by <paramref name="factor"/> using checked arithmetic.</summary>
    /// <exception cref="ArgumentNullException">When <paramref name="numbers"/> is null.</exception>
    /// <exception cref="OverflowException">When any product does not fit in <see cref="int"/>.</exception>
    public static IReadOnlyList<int> MultiplyAll(IEnumerable<int> numbers, int factor)
    {
        ArgumentNullException.ThrowIfNull(numbers);
        return numbers.Select(n => checked(n * factor)).ToArray();
    }

    /// <summary>Returns the largest element.</summary>
    /// <exception cref="ArgumentNullException">When <paramref name="numbers"/> is null.</exception>
    /// <exception cref="ArgumentException">When the sequence is empty.</exception>
    public static int Max(IEnumerable<int> numbers) => Extreme(numbers, larger: true);

    /// <summary>Returns the smallest element.</summary>
    /// <exception cref="ArgumentNullException">When <paramref name="numbers"/> is null.</exception>
    /// <exception cref="ArgumentException">When the sequence is empty.</exception>
    public static int Min(IEnumerable<int> numbers) => Extreme(numbers, larger: false);

    private static int Extreme(IEnumerable<int> numbers, bool larger)
    {
        ArgumentNullException.ThrowIfNull(numbers);
        using var enumerator = numbers.GetEnumerator();
        if (!enumerator.MoveNext())
        {
            throw new ArgumentException("A lista precisa ter ao menos um elemento.", nameof(numbers));
        }

        var best = enumerator.Current;
        while (enumerator.MoveNext())
        {
            best = larger ? Math.Max(best, enumerator.Current) : Math.Min(best, enumerator.Current);
        }

        return best;
    }
}
