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

        CheckInDatePicker.MinimumDate = DateTime.Today;
        CheckInDatePicker.Date = DateTime.Today;
    }

    private void Tabs_CheckedChanged(object sender, CheckedChangedEventArgs e)
    {
        if (!e.Value) return;

        HotelSection.IsVisible = TabHotelRadio.IsChecked;
        RoomsSection.IsVisible = TabRoomsRadio.IsChecked;
        ServicesSection.IsVisible = TabServicesRadio.IsChecked;
    }

    private void NightsStepper_ValueChanged(object sender, ValueChangedEventArgs e)
    {
        NightsLabel.Text = ((int)Math.Round(e.NewValue)).ToString();
    }

    private void BookButton_Clicked(object sender, EventArgs e)
    {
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

    private void AddFavorite_Clicked(object sender, EventArgs e)
    {
        _favoritesCount++;
        FavoritesCountLabel.Text = $"В избранном: {_favoritesCount}";
    }

    private void Share_Clicked(object sender, EventArgs e)
    {
        ChartStatusLabel.Text = "Ссылка скопирована";
        ChartStatusLabel.TextColor = Colors.DarkBlue;
    }

    private void Bar_Tapped(object sender, TappedEventArgs e)
    {
        if (e.Parameter is string value)
        {
            ChartStatusLabel.Text = value;
            ChartStatusLabel.TextColor = Colors.DarkSlateGray;
        }
    }

    private void GuestsPicker_SelectedIndexChanged(object sender, EventArgs e)
    {
        if (GuestsPicker.SelectedIndex != -1)
        {
            PickerResultLabel.Text = $"Гостей: {GuestsPicker.Items[GuestsPicker.SelectedIndex]}";
        }
    }

    private void RoomsCollectionView_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        if (e.CurrentSelection != null && e.CurrentSelection.Count > 0)
        {
            RoomSelectedLabel.Text = $"Выбрано: {e.CurrentSelection[0]}";
            RoomSelectedLabel.TextColor = Colors.Black;
        }
    }

    private void FontSizeSlider_ValueChanged(object sender, ValueChangedEventArgs e)
    {
        int size = (int)Math.Round(e.NewValue);
        SliderValueLabel.Text = size.ToString();
        BeachDescLabel.FontSize = size;
    }

    private void FeedbackEditor_TextChanged(object sender, TextChangedEventArgs e)
    {
        int count = e.NewTextValue?.Length ?? 0;
        CharCountLabel.Text = $"Символов: {count}";
    }
}