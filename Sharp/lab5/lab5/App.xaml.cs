using Microsoft.Maui;
using Microsoft.Maui.Controls;

namespace lab5;

public partial class App : Application
{
    public App()
    {
        InitializeComponent();
        UserAppTheme = AppTheme.Light;
        MainPage = new MainPage();
    }

    protected override Window CreateWindow(IActivationState? activationState)
    {
        var window = base.CreateWindow(activationState);
        window.Title = "Гостиница «Причал»";
        window.Width = 1280;
        window.Height = 720;
        return window;
    }
}