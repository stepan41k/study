using System;

namespace lab6.Models;

public class Room
{
    public string Type { get; set; } = string.Empty;
    public int Capacity { get; set; }
    public double Area { get; set; }
    public int PricePerNight { get; set; }
    public bool SeaView { get; set; }
    public DateTime RenovatedOn { get; set; }
    public string Category { get; set; } = string.Empty;
    public string Photo { get; set; } = string.Empty;
}