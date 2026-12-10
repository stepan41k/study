using Microsoft.Maui;
using Microsoft.Maui.Controls;

namespace lab6;

public partial class App : Application
{
    public App()
    {
        InitializeComponent();
        UserAppTheme = AppTheme.Light;
    }

    protected override Window CreateWindow(IActivationState? activationState)
    {
        return new Window(new V11Page())
        {
            Title = "Гостиница «Причал» (MVVM)",
            Width = 1280,
            Height = 720
        };
    }
}