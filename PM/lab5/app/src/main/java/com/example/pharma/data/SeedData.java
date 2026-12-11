package com.example.pharma.data;

import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.pharma.domain.Severity;

/**
 * Reference data: active substances and interaction rules. It is inserted once,
 * when Room creates the database, and then lives in ordinary tables.
 */
public final class SeedData {

    private static final String[] SUBSTANCES = {
            "Ацетилсалициловая кислота",
            "Ибупрофен",
            "Парацетамол",
            "Варфарин",
            "Омепразол",
            "Амоксициллин",
            "Метронидазол",
            "Симвастатин",
            "Амлодипин",
            "Эналаприл",
            "Метформин",
            "Глибенкламид",
            "Дигоксин",
            "Фуросемид",
            "Спиронолактон",
            "Кетоконазол",
            "Эритромицин",
            "Клопидогрел",
            "Нитроглицерин",
            "Силденафил"
    };

    private SeedData() {
    }

    public static void insert(SupportSQLiteDatabase db) {
        for (int i = 0; i < SUBSTANCES.length; i++) {
            db.execSQL(
                    "INSERT OR IGNORE INTO substance (id, name) VALUES (?, ?)",
                    new Object[]{i + 1, SUBSTANCES[i]});
        }

        insertRule(db, SubstanceIds.WARFARIN, SubstanceIds.IBUPROFEN, Severity.HIGH,
                "Варфарин + ибупрофен: риск желудочно-кишечного кровотечения.",
                "Не сочетать без контроля МНО; при боли рассмотреть парацетамол.");
        insertRule(db, SubstanceIds.WARFARIN, SubstanceIds.ACETYLSALICYLIC_ACID, Severity.HIGH,
                "Варфарин + ацетилсалициловая кислота: усиление кровоточивости.",
                "Избегать сочетания без прямого назначения врача.");
        insertRule(db, SubstanceIds.SIMVASTATIN, SubstanceIds.ERYTHROMYCIN, Severity.HIGH,
                "Симвастатин + эритромицин: риск рабдомиолиза.",
                "Приостановить статин на время антибиотикотерапии.");
        insertRule(db, SubstanceIds.SIMVASTATIN, SubstanceIds.KETOCONAZOLE, Severity.HIGH,
                "Симвастатин + кетоконазол: резкий рост концентрации статина.",
                "Не сочетать; обсудить другой противогрибковый препарат.");
        insertRule(db, SubstanceIds.NITROGLYCERIN, SubstanceIds.SILDENAFIL, Severity.HIGH,
                "Нитроглицерин + силденафил: выраженная гипотензия.",
                "Выдерживать интервал не менее 24–48 часов.");
        insertRule(db, SubstanceIds.WARFARIN, SubstanceIds.METRONIDAZOLE, Severity.HIGH,
                "Варфарин + метронидазол: усиление антикоагулянтного эффекта.",
                "Контролировать МНО в начале и конце курса.");
        insertRule(db, SubstanceIds.ENALAPRIL, SubstanceIds.SPIRONOLACTONE, Severity.HIGH,
                "Эналаприл + спиронолактон: риск гиперкалиемии.",
                "Контролировать калий и креатинин.");
        insertRule(db, SubstanceIds.ACETYLSALICYLIC_ACID, SubstanceIds.IBUPROFEN, Severity.MODERATE,
                "Ацетилсалициловая кислота + ибупрофен: повышенный риск повреждения ЖКТ.",
                "При необходимости добавить гастропротекцию.");
        insertRule(db, SubstanceIds.CLOPIDOGREL, SubstanceIds.OMEPRAZOLE, Severity.MODERATE,
                "Клопидогрел + омепразол: снижение антиагрегантного эффекта.",
                "Предпочесть пантопразол или другой ингибитор протонной помпы.");
        insertRule(db, SubstanceIds.DIGOXIN, SubstanceIds.FUROSEMIDE, Severity.MODERATE,
                "Дигоксин + фуросемид: риск интоксикации на фоне гипокалиемии.",
                "Контролировать калий и уровень дигоксина.");
        insertRule(db, SubstanceIds.METFORMIN, SubstanceIds.FUROSEMIDE, Severity.MODERATE,
                "Метформин + фуросемид: риск лактатацидоза при обезвоживании.",
                "Контролировать функцию почек и водный баланс.");
        insertRule(db, SubstanceIds.GLIBENCLAMIDE, SubstanceIds.SPIRONOLACTONE, Severity.MODERATE,
                "Глибенкламид + спиронолактон: усиление гипогликемии.",
                "Контролировать глюкозу крови.");
        insertRule(db, SubstanceIds.DIGOXIN, SubstanceIds.SPIRONOLACTONE, Severity.MODERATE,
                "Дигоксин + спиронолактон: повышение концентрации дигоксина.",
                "Контролировать уровень дигоксина.");
        insertRule(db, SubstanceIds.ERYTHROMYCIN, SubstanceIds.WARFARIN, Severity.MODERATE,
                "Эритромицин + варфарин: усиление антикоагуляции.",
                "Контролировать МНО.");
        insertRule(db, SubstanceIds.AMOXICILLIN, SubstanceIds.METRONIDAZOLE, Severity.LOW,
                "Амоксициллин + метронидазол: возможное усиление тошноты.",
                "Принимать после еды, следить за самочувствием.");
        insertRule(db, SubstanceIds.OMEPRAZOLE, SubstanceIds.METFORMIN, Severity.LOW,
                "Омепразол + метформин: снижение всасывания витамина B12 при длительном приёме.",
                "Периодически контролировать витамин B12.");
        insertRule(db, SubstanceIds.AMLODIPINE, SubstanceIds.SIMVASTATIN, Severity.LOW,
                "Амлодипин + симвастатин: умеренное повышение концентрации статина.",
                "Не превышать рекомендованную дозу симвастатина.");
        insertRule(db, SubstanceIds.PARACETAMOL, SubstanceIds.WARFARIN, Severity.LOW,
                "Парацетамол + варфарин: возможное усиление МНО при регулярном приёме.",
                "При коротком курсе достаточно контроля МНО.");
    }

    private static void insertRule(SupportSQLiteDatabase db,
                                   int substanceA,
                                   int substanceB,
                                   Severity severity,
                                   String description,
                                   String recommendation) {
        db.execSQL(
                "INSERT OR IGNORE INTO conflict_rule "
                        + "(substanceAId, substanceBId, severity, description, recommendation, createdAt) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                new Object[]{substanceA, substanceB, severity.name(), description, recommendation, 0});
    }
}
