package com.example.domain.model

data class LabValueItem(
    val name: String,
    val range: String,
    val unit: String,
    val clinicalNote: String
)

data class LabCategory(
    val titleAr: String,
    val titleEn: String,
    val items: List<LabValueItem>
)

object LabValuesCatalog {
    val categories: List<LabCategory> = listOf(
        LabCategory(
            titleAr = "غازات الدم والتوازن الحمضي القاعدي",
            titleEn = "ABG & Acid-Base Balance",
            items = listOf(
                LabValueItem("Arterial pH", "7.35 – 7.45", "", "Acidemia < 7.35 | Alkalemia > 7.45"),
                LabValueItem("PaCO2", "35 – 45", "mmHg", "Respiratory component"),
                LabValueItem("HCO3⁻ (Bicarbonate)", "22 – 26", "mEq/L", "Metabolic component"),
                LabValueItem("PaO2", "80 – 100", "mmHg", "Hypoxemia < 60 mmHg"),
                LabValueItem("SaO2", "95 – 100", "%", "Arterial O2 saturation"),
                LabValueItem("Serum Anion Gap", "8 – 12", "mEq/L", "Na⁺ − (Cl⁻ + HCO3⁻)")
            )
        ),
        LabCategory(
            titleAr = "الأيونات والإلكتروليتات",
            titleEn = "Electrolytes & Ions",
            items = listOf(
                LabValueItem("Na⁺ (Extracellular)", "135 – 145", "mEq/L", "ICF ~10–14 mEq/L"),
                LabValueItem("K⁺ (Extracellular)", "3.5 – 5.0", "mEq/L", "ICF ~140–150 mEq/L"),
                LabValueItem("Cl⁻ (Extracellular)", "98 – 106", "mEq/L", "ICF ~4 mEq/L"),
                LabValueItem("Ca²⁺ (Total Serum)", "8.5 – 10.5", "mg/dL", "Free ionized: 4.5–5.3 mg/dL (ECF >> ICF)"),
                LabValueItem("Mg²⁺ (Serum)", "1.5 – 2.5", "mEq/L", "Major intracellular divalent cation"),
                LabValueItem("Phosphate (PO4³⁻)", "2.5 – 4.5", "mg/dL", "Major intracellular buffer")
            )
        ),
        LabCategory(
            titleAr = "الأسموزية وسوائل الجسم والغشاء الخلوي",
            titleEn = "Body Fluids & Membrane Physiology",
            items = listOf(
                LabValueItem("Plasma Osmolarity", "280 – 295", "mOsm/L", "2×Na⁺ + Glucose/18 + BUN/2.8"),
                LabValueItem("Total Body Water (TBW)", "60%", "Body Wt", "ICF 40% | ECF 20% (ISF 15% + Plasma 5%)"),
                LabValueItem("Resting Membrane Potential", "-70 to -90", "mV", "Nerve ~ -70 mV | Skeletal muscle ~ -90 mV"),
                LabValueItem("Nernst Equilibrium (K⁺)", "~ -90", "mV", "EK = -61 log([K⁺]i / [K⁺]o)"),
                LabValueItem("Nernst Equilibrium (Na⁺)", "~ +60", "mV", "ENa = -61 log([Na⁺]i / [Na⁺]o)")
            )
        ),
        LabCategory(
            titleAr = "مؤشرات القلب والدورة الدموية والتنفس",
            titleEn = "Cardiovascular & Respiratory",
            items = listOf(
                LabValueItem("Cardiac Output (CO)", "4.0 – 8.0", "L/min", "CO = HR × Stroke Volume (~70 mL)"),
                LabValueItem("Ejection Fraction (EF)", "55 – 70", "%", "SV / EDV"),
                LabValueItem("Mean Arterial Pressure (MAP)", "70 – 100", "mmHg", "DBP + 1/3(SBP − DBP)"),
                LabValueItem("Tidal Volume (TV)", "~ 500", "mL", "Alveolar ventilation = (TV − VD) × RR"),
                LabValueItem("Functional Residual Capacity", "~ 2,400", "mL", "ERV + RV")
            )
        )
    )
}
