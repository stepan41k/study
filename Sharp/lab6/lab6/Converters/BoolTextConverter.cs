using System;
using System.Globalization;
using Microsoft.Maui.Controls;

namespace lab6.Converters;

public class BoolTextConverter : IValueConverter
{
    public object Convert(object? value, Type targetType, object? parameter, CultureInfo culture)
    {
        return value is bool b && b ? "да" : "нет";
    }

    public object ConvertBack(object? value, Type targetType, object? parameter, CultureInfo culture) => throw new NotImplementedException();
}