package com.example.pharma.data.relation;

import androidx.room.Embedded;
import androidx.room.Junction;
import androidx.room.Relation;

import com.example.pharma.data.entity.Medicine;
import com.example.pharma.data.entity.MedicineSubstance;
import com.example.pharma.data.entity.Substance;

import java.util.ArrayList;
import java.util.List;

/** Medicine together with its active substances, loaded by one query. */
public class MedicineWithSubstances {
    @Embedded
    public Medicine medicine;

    @Relation(
            parentColumn = "id",
            entityColumn = "id",
            associateBy = @Junction(
                    value = MedicineSubstance.class,
                    parentColumn = "medicineId",
                    entityColumn = "substanceId"))
    public List<Substance> substances;

    public MedicineWithSubstances() {
        this.medicine = new Medicine();
        this.substances = new ArrayList<>();
    }

    public String substanceNames() {
        StringBuilder builder = new StringBuilder();
        for (Substance substance : substances) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(substance.name);
        }
        return builder.toString();
    }

    public List<Integer> substanceIds() {
        List<Integer> ids = new ArrayList<>(substances.size());
        for (Substance substance : substances) {
            ids.add(substance.id);
        }
        return ids;
    }
}
