using System.Globalization;

namespace Validacoes.Core;

/// <summary>
/// Text checks with an explicit comparison policy. The default is ordinal, so results
/// do not change with the machine culture; callers opt into culture or case-insensitive
/// matching through <see cref="StringComparison"/>.
/// </summary>
public static class TextValidations
{
    /// <summary>
    /// Counts the characters a reader perceives in <paramref name="text"/> (extended grapheme
    /// clusters), so an emoji with a skin-tone modifier or a letter with a combining accent
    /// counts as one. Use <see cref="string.Length"/> when the UTF-16 storage size is what matters.
    /// </summary>
    /// <exception cref="ArgumentNullException">When <paramref name="text"/> is null.</exception>
    public static int CountCharacters(string text)
    {
        ArgumentNullException.ThrowIfNull(text);
        return CountTextElements(text);
    }

    /// <summary>Tells whether <paramref name="fragment"/> occurs in <paramref name="text"/>.</summary>
    /// <exception cref="ArgumentNullException">When any argument is null.</exception>
    public static bool Contains(string text, string fragment, StringComparison comparison = StringComparison.Ordinal)
    {
        ArgumentNullException.ThrowIfNull(text);
        ArgumentNullException.ThrowIfNull(fragment);
        return text.Contains(fragment, comparison);
    }

    /// <summary>Tells whether <paramref name="text"/> ends with <paramref name="suffix"/>.</summary>
    /// <exception cref="ArgumentNullException">When any argument is null.</exception>
    public static bool EndsWith(string text, string suffix, StringComparison comparison = StringComparison.Ordinal)
    {
        ArgumentNullException.ThrowIfNull(text);
        ArgumentNullException.ThrowIfNull(suffix);
        return text.EndsWith(suffix, comparison);
    }

    /// <summary>
    /// Tells whether <paramref name="text"/> ends with <paramref name="word"/> as a whole word:
    /// the match must be at the end and preceded by the start of the text or a non-letter.
    /// </summary>
    /// <exception cref="ArgumentNullException">When any argument is null.</exception>
    /// <exception cref="ArgumentException">When <paramref name="word"/> is empty.</exception>
    public static bool EndsWithWord(string text, string word, StringComparison comparison = StringComparison.Ordinal)
    {
        ArgumentNullException.ThrowIfNull(text);
        ArgumentException.ThrowIfNullOrEmpty(word);
        var trimmed = text.TrimEnd();
        if (!trimmed.EndsWith(word, comparison))
        {
            return false;
        }

        var boundary = trimmed.Length - word.Length - 1;
        return boundary < 0 || !char.IsLetterOrDigit(trimmed[boundary]);
    }

    internal static int CountTextElements(string text)
    {
        var count = 0;
        var enumerator = StringInfo.GetTextElementEnumerator(text);
        while (enumerator.MoveNext())
        {
            count++;
        }

        return count;
    }
}
