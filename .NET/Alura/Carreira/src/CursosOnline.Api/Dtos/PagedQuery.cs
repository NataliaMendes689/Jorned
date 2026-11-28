namespace CursosOnline.Api.Dtos;

public class PagedQuery
{
    public const int MaxPageSize = 50;

    private int _page = 1;
    private int _pageSize = 10;

    public int Page
    {
        get => _page;
        set => _page = value < 1 ? 1 : value;
    }

    public int PageSize
    {
        get => _pageSize;
        set => _pageSize = value < 1 ? 1 : Math.Min(value, MaxPageSize);
    }

    public int Skip => (int)Math.Min((long)(Page - 1) * PageSize, int.MaxValue);
}
