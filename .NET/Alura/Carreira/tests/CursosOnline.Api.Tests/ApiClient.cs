using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text.Json;

namespace CursosOnline.Api.Tests;

public class ApiClient
{
    private static readonly JsonSerializerOptions JsonOptions = new(JsonSerializerDefaults.Web);

    private readonly HttpClient _http;

    public ApiClient(HttpClient http)
    {
        _http = http;
    }

    public void Authenticate(string accessToken)
    {
        _http.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", accessToken);
    }

    public Task<HttpResponseMessage> GetAsync(string url)
    {
        return _http.GetAsync(url);
    }

    public Task<HttpResponseMessage> PostAsync(string url, object body)
    {
        return _http.PostAsJsonAsync(url, body, JsonOptions);
    }

    public Task<HttpResponseMessage> DeleteAsync(string url)
    {
        return _http.DeleteAsync(url);
    }

    public async Task<JsonElement> ReadAsync(HttpResponseMessage response)
    {
        var content = await response.Content.ReadAsStringAsync();
        return JsonDocument.Parse(content).RootElement;
    }

    public async Task<string> LoginAsync(string email, string password)
    {
        var response = await PostAsync("/api/auth/login", new { email, password });
        response.EnsureSuccessStatusCode();

        var body = await ReadAsync(response);
        return body.GetProperty("accessToken").GetString()!;
    }

    public async Task<string> RegisterAsync(string email, string password)
    {
        var response = await PostAsync("/api/auth/register", new { email, password });
        response.EnsureSuccessStatusCode();

        var body = await ReadAsync(response);
        return body.GetProperty("id").GetString()!;
    }
}
