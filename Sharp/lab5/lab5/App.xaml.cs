using Microsoft.Maui;
using Microsoft.Maui.Controls;

namespace lab5;

public partial class App : Application
{
    public App()
    {
        InitializeComponent();
        UserAppTheme = AppTheme.Light;
    }

    protected override Window CreateWindow(IActivationState? activationState)
    {
        var window = new Window(new MainPage());
#if WINDOWS
        window.Title = "Гостиница «Причал»";
        window.Width = 1280;
        window.Height = 720;
#endif
        return window;
    }
}