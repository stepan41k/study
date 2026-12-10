using lab6.ViewModels;
using Microsoft.Maui.Controls;

namespace lab6;

public partial class V11Page : ContentPage
{
    public V11Page()
    {
        InitializeComponent();
        BindingContext = new V11ViewModel();
    }
}