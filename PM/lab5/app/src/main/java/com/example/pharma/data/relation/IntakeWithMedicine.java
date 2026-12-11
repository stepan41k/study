package com.example.pharma.data.relation;

import androidx.room.Embedded;
import androidx.room.Relation;

import com.example.pharma.data.entity.Intake;
import com.example.pharma.data.entity.Medicine;

/** A scheduled intake together with the medicine it belongs to. */
public class IntakeWithMedicine {
    @Embedded
    public Intake intake;

    @Relation(parentColumn = "medicineId", entityColumn = "id")
    public Medicine medicine;

    public IntakeWithMedicine() {
        this.intake = new Intake();
        this.medicine = new Medicine();
    }
}
