using System;
using System.Collections.Generic;

namespace lab6.Models;

public static class RoomData
{
    public static List<Room> All { get; } = new()
    {
        new Room { Type = "Стандарт", Capacity = 2, Area = 18.5, PricePerNight = 4500, SeaView = false, Category = "Стандарт", Photo = "v11_card1.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Стандарт с видом на море", Capacity = 2, Area = 18.5, PricePerNight = 5600, SeaView = true, Category = "Стандарт", Photo = "v11_card2.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Стандарт одноместный", Capacity = 1, Area = 14.0, PricePerNight = 3800, SeaView = false, Category = "Стандарт", Photo = "v11_card3.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Комфорт", Capacity = 3, Area = 24.0, PricePerNight = 6900, SeaView = false, Category = "Комфорт", Photo = "v11_card1.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Комфорт Плюс", Capacity = 3, Area = 26.5, PricePerNight = 7400, SeaView = true, Category = "Комфорт", Photo = "v11_card2.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Семейный", Capacity = 4, Area = 32.0, PricePerNight = 8200, SeaView = false, Category = "Семейный", Photo = "v11_card3.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Семейный с балконом", Capacity = 4, Area = 35.0, PricePerNight = 9100, SeaView = true, Category = "Семейный", Photo = "v11_card1.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Полулюкс", Capacity = 2, Area = 28.0, PricePerNight = 9800, SeaView = true, Category = "Люкс", Photo = "v11_card2.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Люкс", Capacity = 2, Area = 42.0, PricePerNight = 12500, SeaView = true, Category = "Люкс", Photo = "v11_card3.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Президентский люкс", Capacity = 4, Area = 75.0, PricePerNight = 25000, SeaView = true, Category = "Люкс", Photo = "v11_card1.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Джуниор Сюит", Capacity = 2, Area = 30.0, PricePerNight = 8500, SeaView = false, Category = "Комфорт", Photo = "v11_card2.png", RenovatedOn = DateTime.Today },
        new Room { Type = "Эконом", Capacity = 1, Area = 12.0, PricePerNight = 2900, SeaView = false, Category = "Эконом", Photo = "v11_card3.png", RenovatedOn = DateTime.Today }
    };
}