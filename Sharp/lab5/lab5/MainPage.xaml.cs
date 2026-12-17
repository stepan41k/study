using System;
using Microsoft.Maui.Controls;

namespace lab5;

public partial class MainPage : ContentPage
{
    private int _sentCount = 0;
    private int _favoritesCount = 0;

    public MainPage()
    {
        InitializeComponent();

        // Дата заезда: минимальная дата – сегодняшняя
        CheckInDatePicker.MinimumDate = DateTime.Today;
        CheckInDatePicker.Date = DateTime.Today;
    }

    // Переключение вкладок «Отель», «Номера», «Услуги»
    private void Tabs_CheckedChanged(object sender, CheckedChangedEventArgs e)
    {
        if (!e.Value) return;

        HotelSection.IsVisible = TabHotelRadio.IsChecked;
        RoomsSection.IsVisible = TabRoomsRadio.IsChecked;
        ServicesSection.IsVisible = TabServicesRadio.IsChecked;
    }

    // 10) Stepper: Ночей
    private void NightsStepper_ValueChanged(object sender, ValueChangedEventArgs e)
    {
        NightsLabel.Text = ((int)Math.Round(e.NewValue)).ToString();
    }

    // 13) Кнопка «Забронировать» (с валидацией и подсчетом)
    private void BookButton_Clicked(object sender, EventArgs e)
    {
        // Проверка пустого Entry
        if (string.IsNullOrWhiteSpace(GuestEntry.Text))
        {
            FormMessageLabel.TextColor = Colors.Red;
            FormMessageLabel.Text = "Ошибка: Заполните поле «Гость»!";
            return;
        }

        _sentCount++;
        SentCountLabel.Text = $"Отправлено: {_sentCount}";

        string bedType = DoubleBedRadio.IsChecked ? "Двуспальная" : "Две раздельные";
        string breakfast = BreakfastSwitch.IsToggled ? "да" : "нет";

        FormMessageLabel.TextColor = Colors.DarkGreen;
        FormMessageLabel.Text = $"Забронировать\n" +
                                $"Гость: {GuestEntry.Text.Trim()}\n" +
                                $"Дата заезда: {CheckInDatePicker.Date:dd.MM.yyyy}\n" +
                                $"Ночей: {NightsLabel.Text}\n" +
                                $"Завтрак: {breakfast}\n" +
                                $"Кровать: {bedType}";
    }

    // Контекстное меню карточек: «В избранное»
    private void AddFavorite_Clicked(object sender, EventArgs e)
    {
        _favoritesCount++;
        FavoritesCountLabel.Text = $"В избранном: {_favoritesCount}";
    }

    // Контекстное меню карточек: «Поделиться»
    private void Share_Clicked(object sender, EventArgs e)
    {
        ChartStatusLabel.Text = "Ссылка скопирована";
        ChartStatusLabel.TextColor = Colors.DarkBlue;
    }

    // Нажатие на столбик графика загрузки
    private void Bar_Tapped(object sender, TappedEventArgs e)
    {
        if (e.Parameter is string value)
        {
            ChartStatusLabel.Text = value;
            ChartStatusLabel.TextColor = Colors.DarkSlateGray;
        }
    }

    // 14) Выбор в Picker (Гостей)
    private void GuestsPicker_SelectedIndexChanged(object sender, EventArgs e)
    {
        if (GuestsPicker.SelectedIndex != -1)
        {
            PickerResultLabel.Text = $"Гостей: {GuestsPicker.Items[GuestsPicker.SelectedIndex]}";
        }
    }

    // 15) Выбор в CollectionView
    private void RoomsCollectionView_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        if (e.CurrentSelection != null && e.CurrentSelection.Count > 0)
        {
            RoomSelectedLabel.Text = $"Выбрано: {e.CurrentSelection[0]}";
            RoomSelectedLabel.TextColor = Colors.Black;
        }
    }

    // 19) Slider: изменение размера шрифта описания
    private void FontSizeSlider_ValueChanged(object sender, ValueChangedEventArgs e)
    {
        int size = (int)Math.Round(e.NewValue);
        SliderValueLabel.Text = size.ToString();
        BeachDescLabel.FontSize = size;
    }

    // 20) Editor: подсчет символов
    private void FeedbackEditor_TextChanged(object sender, TextChangedEventArgs e)
    {
        int count = e.NewTextValue?.Length ?? 0;
        CharCountLabel.Text = $"Символов: {count}";
    }
}