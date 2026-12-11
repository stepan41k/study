using System;
using System.Collections.Generic;
using System.Globalization;
using System.IO;
using System.Linq;
using System.Net.Http;
using System.Net;
using System.Net.Sockets;
using System.Threading.Tasks;
using HtmlAgilityPack;
using Microsoft.EntityFrameworkCore;
using Newtonsoft.Json;

using JsonSerializer = Newtonsoft.Json.JsonSerializer;
using JsonException = Newtonsoft.Json.JsonException;

namespace CatalogScraper
{
    #region 1. Собственный тип и JSON-конвертер

    [Newtonsoft.Json.JsonConverter(typeof(WinRateJsonConverter))]
    public class WinRate : IComparable<WinRate>
    {
        public double Value { get; set; }

        public WinRate() { }
        public WinRate(double value) => Value = value;

        public override string ToString() => $"{Value * 100:F1}%";

        public int CompareTo(WinRate? other) => Value.CompareTo(other?.Value ?? 0);

        public static WinRate Parse(string text)
        {
            if (string.IsNullOrWhiteSpace(text))
                throw new FormatException("Пустая строка процента побед.");

            string cleaned = text.Trim().Replace("%", "");
            if (double.TryParse(cleaned, NumberStyles.Any, CultureInfo.InvariantCulture, out double val))
            {
                double normalized = val > 1.0 ? val / 100.0 : val;
                return new WinRate(normalized);
            }
            throw new FormatException($"Не удалось распознать процент побед из '{text}'");
        }
    }

    public class WinRateJsonConverter : Newtonsoft.Json.JsonConverter<WinRate>
    {
        public override void WriteJson(JsonWriter writer, WinRate? value, JsonSerializer serializer)
        {
            if (value == null)
                writer.WriteNull();
            else
                writer.WriteValue(value.ToString());
        }

        public override WinRate? ReadJson(JsonReader reader, Type objectType, WinRate? existingValue, bool hasExisting, JsonSerializer serializer)
        {
            if (reader.TokenType == JsonToken.Null) return null;

            if (reader.Value is string str)
                return WinRate.Parse(str);

            if (reader.Value is double d)
                return new WinRate(d > 1.0 ? d / 100.0 : d);

            if (reader.Value is long l)
                return new WinRate(l > 1.0 ? (double)l / 100.0 : (double)l);

            throw new JsonSerializationException($"Неверный тип данных: {reader.Value}");
        }
    }

    #endregion

    #region 2. Модели данных

    public class Team
    {
        public int Id { get; set; }
        public string Name { get; set; } = string.Empty;
        public List<TeamSeason> Seasons { get; set; } = new();
    }

    public class TeamSeason
    {
        public int Id { get; set; }
        public string Code { get; set; } = string.Empty;
        public int Year { get; set; }
        public int Wins { get; set; }
        public int Losses { get; set; }
        public int GoalsFor { get; set; }
        public int GoalsAgainst { get; set; }
        public WinRate Pct { get; set; } = new(0);

        public int TeamId { get; set; }

        [Newtonsoft.Json.JsonIgnore]
        public Team? Team { get; set; }
    }

    #endregion

    #region 3. Контекст базы данных

    public class AppDbContext : DbContext
    {
        public DbSet<Team> Teams => Set<Team>();
        public DbSet<TeamSeason> TeamSeasons => Set<TeamSeason>();

        protected override void OnConfiguring(DbContextOptionsBuilder options)
        {
            options.UseSqlite("Data Source=catalog.db");
        }

        protected override void OnModelCreating(ModelBuilder modelBuilder)
        {
            modelBuilder.Entity<TeamSeason>()
                .HasIndex(s => s.Code)
                .IsUnique();

            modelBuilder.Entity<TeamSeason>()
                .Property(s => s.Pct)
                .HasConversion(
                    v => v.Value,
                    v => new WinRate(v)
                );

            modelBuilder.Entity<Team>()
                .HasMany(t => t.Seasons)
                .WithOne(s => s.Team)
                .HasForeignKey(s => s.TeamId)
                .OnDelete(DeleteBehavior.Cascade);
        }
    }

    #endregion

    #region 4. Меню и логика приложения

    internal class Program
    {
        private static readonly HttpClient Http = new HttpClient(new SocketsHttpHandler
        {
            AllowAutoRedirect = true,
            AutomaticDecompression = DecompressionMethods.All,
            
            ConnectCallback = async (context, cancellationToken) =>
            {
                var entry = await Dns.GetHostEntryAsync(context.DnsEndPoint.Host, AddressFamily.InterNetwork, cancellationToken);
                var ip = entry.AddressList.FirstOrDefault(a => a.AddressFamily == AddressFamily.InterNetwork)
                         ?? throw new InvalidOperationException("IPv4 адрес не найден");
        
                var socket = new Socket(AddressFamily.InterNetwork, SocketType.Stream, ProtocolType.Tcp);
                await socket.ConnectAsync(ip, context.DnsEndPoint.Port, cancellationToken);
                return new NetworkStream(socket, ownsSocket: true);
            }
        })
        {
            Timeout = TimeSpan.FromSeconds(20)
        };

        private static readonly string OfflineHtmlPath = Path.Combine(AppContext.BaseDirectory, "data", "page-1.html");

        static async Task Main(string[] args)
        {
            Http.DefaultRequestHeaders.Clear();
                Http.DefaultRequestHeaders.Add("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36");
                Http.DefaultRequestHeaders.Add("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8");
                Http.DefaultRequestHeaders.Add("Accept-Language", "en-US,en;q=0.9");

            await using (var db = new AppDbContext())
            {
                await db.Database.EnsureCreatedAsync();
            }

            bool exit = false;
            while (!exit)
            {
                Console.ForegroundColor = ConsoleColor.Cyan;
                Console.WriteLine("\n");
                Console.ResetColor();
                Console.WriteLine(" 1. Загрузить данные с сайта (онлайн, 3 страницы >= 75 записей)");
                Console.WriteLine(" 2. Разобрать сохранённый файл HTML (офлайн, без сети)");
                Console.WriteLine(" 3. Просмотр первых 100 записей (с выбором сортировки)");
                Console.WriteLine(" 4. Показать уникальные значения поля (Команды / Года)");
                Console.WriteLine(" 5. Поиск по подстроке названия и диапазону побед");
                Console.WriteLine(" 6. Сводка по родительской таблице (команды, кол-во сезонов, средний Win%)");
                Console.WriteLine(" 7. Удалить отдельную запись сезона по коду");
                Console.WriteLine(" 8. Удалить команду со всеми её сезонами");
                Console.WriteLine(" 9. Очистить всю базу данных");
                Console.WriteLine("10. Экспорт данных в JSON");
                Console.WriteLine("11. Импорт данных из JSON");
                Console.WriteLine(" 0. Выход");

                string? choice = Console.ReadLine()?.Trim();
                Console.WriteLine();

                try
                {
                    switch (choice)
                    {
                        case "1": await ScrapeOnlineAsync(); break;
                        case "2": await ParseOfflineHtmlAsync(); break;
                        case "3": await ShowTop100Async(); break;
                        case "4": await ShowUniqueValuesAsync(); break;
                        case "5": await SearchAsync(); break;
                        case "6": await ShowParentSummaryAsync(); break;
                        case "7": await DeleteSingleRecordAsync(); break;
                        case "8": await DeleteParentRecordAsync(); break;
                        case "9": await ClearDatabaseAsync(); break;
                        case "10": await ExportJsonAsync(); break;
                        case "11": await ImportJsonAsync(); break;
                        case "0": exit = true; break;
                        default:
                            Console.WriteLine("Неизвестный пункт меню.");
                            break;
                    }
                }
                catch (Exception ex)
                {
                    Console.ForegroundColor = ConsoleColor.Red;
                    Console.WriteLine($"[ОШИБКА]: {ex.Message}");
                    Console.ResetColor();
                }
            }
        }

        private static async Task ScrapeOnlineAsync()
        {
            Console.WriteLine("Начало онлайн-сбора (scrapethissite.com)...");
            int totalAdded = 0;
            int totalSkipped = 0;

            for (int page = 1; page <= 3; page++)
            {
                string url = $"https://www.scrapethissite.com/pages/forms/?page_num={page}";
                Console.WriteLine($"Загрузка страницы {page}...");

                string html;
                try
                {
                    using var response = await Http.GetAsync(url);
                    if (!response.IsSuccessStatusCode)
                    {
                        Console.WriteLine($"Ошибка страницы {page}: HTTP {(int)response.StatusCode}. Пропуск.");
                        continue;
                    }
                    html = await response.Content.ReadAsStringAsync();

                    if (page == 1)
                    {
                        string dir = Path.GetDirectoryName(OfflineHtmlPath)!;
                        if (!Directory.Exists(dir)) Directory.CreateDirectory(dir);
                        await File.WriteAllTextAsync(OfflineHtmlPath, html);
                        Console.WriteLine($"[Офлайн] HTML сохранён в: {OfflineHtmlPath}");
                    }
                }
                catch (Exception ex)
                {
                    Console.WriteLine($"Ошибка при загрузке страницы {page}: {ex.Message}. Пропуск.");
                    continue;
                }

                var (added, skipped) = await ParseAndSaveHtmlAsync(html);
                totalAdded += added;
                totalSkipped += skipped;

                await Task.Delay(500);
            }

            Console.ForegroundColor = ConsoleColor.Green;
            Console.WriteLine($"\nСбор завершён! Добавлено: {totalAdded}, пропущено дубликатов: {totalSkipped}");
            Console.ResetColor();
        }

        private static async Task ParseOfflineHtmlAsync()
        {
            if (!File.Exists(OfflineHtmlPath))
            {
                Console.ForegroundColor = ConsoleColor.Yellow;
                Console.WriteLine($"Файл {OfflineHtmlPath} не найден. Сначала выполните онлайн-загрузку (пункт 1).");
                Console.ResetColor();
                return;
            }

            Console.WriteLine($"Чтение HTML из: {OfflineHtmlPath}");
            string html = await File.ReadAllTextAsync(OfflineHtmlPath);

            var (added, skipped) = await ParseAndSaveHtmlAsync(html);
            Console.ForegroundColor = ConsoleColor.Green;
            Console.WriteLine($"Офлайн-разбор завершён! Добавлено: {added}, пропущено дубликатов: {skipped}");
            Console.ResetColor();
        }

        private static async Task<(int added, int skipped)> ParseAndSaveHtmlAsync(string html)
        {
            var doc = new HtmlDocument();
            doc.LoadHtml(html);

            var rows = doc.DocumentNode.SelectNodes("//table[contains(@class,'table')]//tr[@class='team']");
            if (rows == null || rows.Count == 0) return (0, 0);

            int addedCount = 0;
            int skippedCount = 0;

            await using var db = new AppDbContext();

            foreach (var row in rows)
            {
                try
                {
                    var nameNode = row.SelectSingleNode("./td[@class='name']");
                    var yearNode = row.SelectSingleNode("./td[@class='year']");
                    var winsNode = row.SelectSingleNode("./td[@class='wins']");
                    var lossesNode = row.SelectSingleNode("./td[@class='losses']");
                    var pctNode = row.SelectSingleNode("./td[contains(@class, 'pct')]");
                    var gfNode = row.SelectSingleNode("./td[@class='gf']");
                    var gaNode = row.SelectSingleNode("./td[@class='ga']");

                    if (nameNode == null || yearNode == null || winsNode == null) continue;

                    string teamName = HtmlEntity.DeEntitize(nameNode.InnerText).Trim();
                    int year = int.Parse(yearNode.InnerText.Trim());
                    int wins = int.Parse(winsNode.InnerText.Trim());
                    int losses = int.Parse(lossesNode?.InnerText.Trim() ?? "0");
                    int gf = int.Parse(gfNode?.InnerText.Trim() ?? "0");
                    int ga = int.Parse(gaNode?.InnerText.Trim() ?? "0");
                    WinRate winRate = WinRate.Parse(pctNode?.InnerText.Trim() ?? "0.0");

                    string uniqueCode = $"{teamName}-{year}";

                    bool exists = await db.TeamSeasons.AnyAsync(s => s.Code == uniqueCode)
                                  || db.TeamSeasons.Local.Any(s => s.Code == uniqueCode);
                    if (exists)
                    {
                        skippedCount++;
                        continue;
                    }

                    Team? team = db.Teams.Local.FirstOrDefault(t => t.Name == teamName)
                                 ?? await db.Teams.FirstOrDefaultAsync(t => t.Name == teamName);

                    if (team == null)
                    {
                        team = new Team { Name = teamName };
                        db.Teams.Add(team);
                    }

                    var season = new TeamSeason
                    {
                        Code = uniqueCode,
                        Year = year,
                        Wins = wins,
                        Losses = losses,
                        GoalsFor = gf,
                        GoalsAgainst = ga,
                        Pct = winRate,
                        Team = team
                    };

                    team.Seasons.Add(season);
                    addedCount++;
                }
                catch
                {
                    continue;
                }
            }

            await db.SaveChangesAsync();
            return (addedCount, skippedCount);
        }

        private static async Task ShowTop100Async()
        {
            await using var db = new AppDbContext();

            Console.WriteLine("Сортировка: 1 - Год, 2 - Победы, 3 - WinRate");
            Console.Write("Выбор: ");
            string? sortChoice = Console.ReadLine();

            IQueryable<TeamSeason> query = db.TeamSeasons.Include(s => s.Team);

            query = sortChoice switch
            {
                "2" => query.OrderByDescending(s => s.Wins),
               "3" => query.OrderByDescending(s => s.Pct),
               _ => query.OrderByDescending(s => s.Year)
            };

            var items = await query.Take(100).ToListAsync();
            if (items.Count == 0)
            {
                Console.WriteLine("База данных пуста.");
                return;
            }

            Console.WriteLine($"\n{"Код",-30} | {"Год",-5} | {"Победы",-6} | {"Поражения",-9} | {"Win%",-7} | {"GF",-4} | {"GA",-4}");
            Console.WriteLine(new string('-', 78));
            foreach (var s in items)
            {
                Console.WriteLine($"{s.Code,-30} | {s.Year,-5} | {s.Wins,-6} | {s.Losses,-9} | {s.Pct,-7} | {s.GoalsFor,-4} | {s.GoalsAgainst,-4}");
            }
            Console.WriteLine($"Всего выведено: {items.Count}");
        }

        private static async Task ShowUniqueValuesAsync()
        {
            await using var db = new AppDbContext();

            Console.WriteLine("1 - Команды, 2 - Года");
            Console.Write("Выбор: ");
            string? opt = Console.ReadLine();

            if (opt == "1")
            {
                var teams = await db.Teams.Select(t => t.Name).Distinct().OrderBy(n => n).ToListAsync();
                Console.WriteLine($"\nУникальные команды ({teams.Count}):");
                foreach (var t in teams) Console.WriteLine($" • {t}");
            }
            else
            {
                var years = await db.TeamSeasons.Select(s => s.Year).Distinct().OrderBy(y => y).ToListAsync();
                Console.WriteLine($"\nУникальные года ({years.Count}):");
                foreach (var y in years) Console.WriteLine($" • {y}");
            }
        }

        private static async Task SearchAsync()
        {
            await using var db = new AppDbContext();

            Console.Write("Подстрока названия команды: ");
            string queryName = Console.ReadLine()?.Trim() ?? "";

            Console.Write("Мин. побед (Enter для 0): ");
            int.TryParse(Console.ReadLine(), out int minWins);

            Console.Write("Макс. побед (Enter для 100): ");
            if (!int.TryParse(Console.ReadLine(), out int maxWins)) maxWins = 100;

            var results = await db.TeamSeasons
                .Include(s => s.Team)
                .Where(s => s.Team!.Name.ToLower().Contains(queryName.ToLower())
                            && s.Wins >= minWins && s.Wins <= maxWins)
                .OrderByDescending(s => s.Wins)
                .ToListAsync();

            Console.WriteLine($"\nНайдено записей: {results.Count}");
            foreach (var s in results)
            {
                Console.WriteLine($" • {s.Team?.Name} ({s.Year}): Побед: {s.Wins}, WinRate: {s.Pct}, Ключ: {s.Code}");
            }
        }

        private static async Task ShowParentSummaryAsync()
        {
            await using var db = new AppDbContext();
        
            // 1. Загружаем команды вместе с сезонами из базы в память (SQL: SELECT с JOIN)
            var teams = await db.Teams
                .Include(t => t.Seasons)
                .AsNoTracking()
                .ToListAsync();
        
            if (teams.Count == 0)
            {
                Console.WriteLine("Данные отсутствуют. Сначала загрузите данные (пункт 1 или 2).");
                return;
            }
        
            // 2. Вычисляем агрегаты (Count, Average) в памяти через обычный LINQ to Objects
            var summary = teams
                .Select(t => new
                {
                    t.Name,
                    Count = t.Seasons.Count,
                    AvgWins = t.Seasons.Count > 0 ? t.Seasons.Average(s => s.Wins) : 0.0,
                    AvgWinRate = t.Seasons.Count > 0 ? t.Seasons.Average(s => s.Pct.Value) : 0.0
                })
                .OrderByDescending(x => x.Count)
                .ToList();
        
            Console.WriteLine($"\n{"Команда",-30} | {"Сезонов",-8} | {"Ср. побед",-10} | {"Ср. WinRate",-10}");
            Console.WriteLine(new string('-', 68));
            foreach (var item in summary)
            {
                Console.WriteLine($"{item.Name,-30} | {item.Count,-8} | {item.AvgWins,-10:F1} | {item.AvgWinRate * 100,-9:F1}%");
            }
        }

        private static async Task DeleteSingleRecordAsync()
        {
            await using var db = new AppDbContext();

            Console.Write("Введите уникальный код записи (например, 'Boston Bruins-1990'): ");
            string? code = Console.ReadLine()?.Trim();

            var record = await db.TeamSeasons.FirstOrDefaultAsync(s => s.Code == code);
            if (record == null)
            {
                Console.WriteLine("Запись не найдена.");
                return;
            }

            db.TeamSeasons.Remove(record);
            await db.SaveChangesAsync();
            Console.ForegroundColor = ConsoleColor.Green;
            Console.WriteLine($"Запись '{code}' успешно удалена.");
            Console.ResetColor();
        }

        private static async Task DeleteParentRecordAsync()
        {
            await using var db = new AppDbContext();

            Console.Write("Введите точное название команды: ");
            string? teamName = Console.ReadLine()?.Trim();

            var team = await db.Teams.Include(t => t.Seasons).FirstOrDefaultAsync(t => t.Name == teamName);
            if (team == null)
            {
                Console.WriteLine("Команда не найдена.");
                return;
            }

            int count = team.Seasons.Count;
            db.Teams.Remove(team);
            await db.SaveChangesAsync();
            Console.ForegroundColor = ConsoleColor.Green;
            Console.WriteLine($"Команда '{teamName}' и {count} связанных сезонов удалены.");
            Console.ResetColor();
        }

        private static async Task ClearDatabaseAsync()
        {
            Console.Write("Удалить ВСЕ данные? (y/n): ");
            if (Console.ReadLine()?.Trim().ToLower() != "y") return;

            await using var db = new AppDbContext();
            await db.TeamSeasons.ExecuteDeleteAsync();
            await db.Teams.ExecuteDeleteAsync();
            Console.ForegroundColor = ConsoleColor.Green;
            Console.WriteLine("База данных очищена.");
            Console.ResetColor();
        }

        private static async Task ExportJsonAsync()
        {
            Console.Write("Путь сохранения (по умолчанию 'export/catalog.json'): ");
            string? path = Console.ReadLine()?.Trim();
            if (string.IsNullOrEmpty(path)) path = Path.Combine("export", "catalog.json");

            string? dir = Path.GetDirectoryName(path);
            if (!string.IsNullOrEmpty(dir) && !Directory.Exists(dir))
            {
                Directory.CreateDirectory(dir);
            }

            await using var db = new AppDbContext();

            var data = await db.Teams
                .Include(t => t.Seasons)
                .AsNoTracking()
                .ToListAsync();

            var settings = new JsonSerializerSettings
            {
                Formatting = Formatting.Indented,
                ReferenceLoopHandling = ReferenceLoopHandling.Ignore
            };

            string json = JsonConvert.SerializeObject(data, settings);
            await File.WriteAllTextAsync(path, json);

            Console.ForegroundColor = ConsoleColor.Green;
            Console.WriteLine($"Экспортировано команд: {data.Count} в файл '{path}'");
            Console.ResetColor();
        }

        private static async Task ImportJsonAsync()
        {
            Console.Write("Путь к JSON файлу (по умолчанию 'export/catalog.json'): ");
            string? path = Console.ReadLine()?.Trim();
            if (string.IsNullOrEmpty(path)) path = Path.Combine("export", "catalog.json");

            if (!File.Exists(path))
            {
                Console.ForegroundColor = ConsoleColor.Yellow;
                Console.WriteLine($"Файл '{path}' не найден!");
                Console.ResetColor();
                return;
            }

            string json = await File.ReadAllTextAsync(path);

            List<Team>? importedTeams;
            try
            {
                importedTeams = JsonConvert.DeserializeObject<List<Team>>(json);
            }
            catch (JsonException ex)
            {
                Console.ForegroundColor = ConsoleColor.Red;
                Console.WriteLine($"Ошибка формата JSON: {ex.Message}");
                Console.ResetColor();
                return;
            }

            if (importedTeams == null) return;

            int addedCount = 0;
            int skippedCount = 0;
            int invalidCount = 0;

            await using var db = new AppDbContext();

            foreach (var teamData in importedTeams)
            {
                if (string.IsNullOrWhiteSpace(teamData.Name))
                {
                    invalidCount++;
                    continue;
                }

                Team? team = db.Teams.Local.FirstOrDefault(t => t.Name == teamData.Name)
                             ?? await db.Teams.FirstOrDefaultAsync(t => t.Name == teamData.Name);

                if (team == null)
                {
                    team = new Team { Name = teamData.Name };
                    db.Teams.Add(team);
                }

                foreach (var season in teamData.Seasons)
                {
                    if (season.Year <= 1800 || season.Wins < 0 || string.IsNullOrWhiteSpace(season.Code))
                    {
                        invalidCount++;
                        continue;
                    }

                    bool exists = await db.TeamSeasons.AnyAsync(s => s.Code == season.Code)
                                  || db.TeamSeasons.Local.Any(s => s.Code == season.Code);

                    if (exists)
                    {
                        skippedCount++;
                        continue;
                    }

                    var newSeason = new TeamSeason
                    {
                        Code = season.Code,
                        Year = season.Year,
                        Wins = season.Wins,
                        Losses = season.Losses,
                        GoalsFor = season.GoalsFor,
                        GoalsAgainst = season.GoalsAgainst,
                        Pct = season.Pct ?? new WinRate(0),
                        Team = team
                    };

                    team.Seasons.Add(newSeason);
                    addedCount++;
                }
            }

            await db.SaveChangesAsync();

            Console.ForegroundColor = ConsoleColor.Green;
            Console.WriteLine($"Импорт завершён: добавлено {addedCount}, пропущено дубликатов {skippedCount}, некорректных {invalidCount}");
            Console.ResetColor();
        }

        #endregion
    }
}
