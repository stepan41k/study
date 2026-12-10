using System;
using System.Collections.Generic;
using System.Collections.ObjectModel;
using System.Linq;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using lab6.Models;

namespace lab6.ViewModels;

public partial class V11ViewModel : ObservableObject
{
    private int _sentCounter = 0;
    private int _favoriteCounter = 0;

    // Списки для чтения
    public ObservableCollection<Room> Items { get; }
    public List<Room> Featured { get; }
    public DateTime Today => DateTime.Today;
    public List<string> PickerOptions { get; } = new() { "1", "2", "3", "4" };
    public List<string> Tags { get; } = new() { "#бассейн", "#завтрак", "#трансфер", "#парковка" };
    public List<BarItem> Bars { get; }

    // Свойства с отслеживанием изменений
    [ObservableProperty]
    private string _selectedText = "Ничего не выбрано";

    [ObservableProperty]
    private Room? _selected;

    [ObservableProperty]
    private string? _pickerChoice;

    [ObservableProperty]
    [NotifyCanExecuteChangedFor(nameof(SubmitCommand))]
    private string _name = string.Empty;

    [ObservableProperty]
    private DateTime? _formDate = DateTime.Today;

    [ObservableProperty]
    private double _formCount = 1;

    [ObservableProperty]
    private bool _formFlag = false;

    [ObservableProperty]
    private object _formOption = "Двуспальная";

    [ObservableProperty]
    private string _sentText = "Отправлено: 0";

    [ObservableProperty]
    private string _resultText = string.Empty;

    [ObservableProperty]
    [NotifyPropertyChangedFor(nameof(ReviewCount))]
    private string _review = string.Empty;

    public string ReviewCount => $"Символов: {Review?.Length ?? 0}";

    [ObservableProperty]
    private string _favoriteText = "Правый щелчок по карточке – «В избранное». В избранном: 0";

    [ObservableProperty]
    private string _shapeText = "Загрузка по месяцам: нажмите на столбик";

    public V11ViewModel()
    {
        Items = new ObservableCollection<Room>(RoomData.All);
        Featured = RoomData.All.Take(3).ToList();

        Bars = new List<BarItem>
        {
            new() { Day = "Июн", Value = 70 },
            new() { Day = "Июл", Value = 95 },
            new() { Day = "Авг", Value = 100 },
            new() { Day = "Сен", Value = 80 },
            new() { Day = "Окт", Value = 50 },
            new() { Day = "Ноя", Value = 35 }
        };
    }

    partial void OnPickerChoiceChanged(string? value)
    {
        if (!string.IsNullOrEmpty(value))
        {
            SelectedText = $"Гостей: {value}";
        }
    }

    partial void OnSelectedChanged(Room? value)
    {
        SelectedText = value != null ? $"Выбрано: {value.Type}" : "Ничего не выбрано";
    }

    [RelayCommand]
    private void Favorite()
    {
        _favoriteCounter++;
        FavoriteText = $"Правый щелчок по карточке – «В избранное». В избранном: {_favoriteCounter}";
    }

    [RelayCommand]
    private void Bar(BarItem item)
    {
        if (item != null)
        {
            ShapeText = $"{item.Day}: {item.Value}%";
        }
    }

    private bool CanSubmit() => !string.IsNullOrWhiteSpace(Name);

    [RelayCommand(CanExecute = nameof(CanSubmit))]
    private void Submit()
    {
        _sentCounter++;
        SentText = $"Отправлено: {_sentCounter}";

        string breakfast = FormFlag ? "да" : "нет";
        string dateStr = FormDate?.ToString("dd.MM.yyyy") ?? DateTime.Today.ToString("dd.MM.yyyy");

        ResultText = $"Гость: {Name.Trim()}; Дата заезда: {dateStr}; Ночей: {(int)FormCount}; Завтрак: {breakfast}; Кровать: {FormOption}";
    }
}