namespace lab6.Models;

public class BarItem
{
    public string Day { get; set; } = string.Empty;
    public int Value { get; set; }
    public double Height => Value * 0.7; // Вычисляемая высота
}