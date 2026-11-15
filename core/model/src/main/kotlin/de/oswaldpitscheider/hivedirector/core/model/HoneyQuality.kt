package de.oswaldpitscheider.hivedirector.core.model

/** HQ-01: the kind of honey that decides some of the limits of HQ-02. */
enum class QualityClass(override val code: String) : StableCode {
    BLOSSOM("BLOSSOM"),
    /** Honeydew honey, also mixed with blossom honey. */
    HONEYDEW("HONEYDEW"),
    CHESTNUT("CHESTNUT"),
    /** Heather honey (Calluna). */
    HEATHER("HEATHER"),
    LINDEN("LINDEN"),
    /** Honey naturally low in enzymes, such as robinia or gamander honey. */
    LOW_ENZYME("LOW_ENZYME"),
    ;

    companion object {
        fun fromCode(code: String): QualityClass? = stableCodeOf<QualityClass>(code)
    }
}

/** HQ-03: the values of a lab analysis, each stored in thousandths of its unit. */
enum class HoneyValue {
    /** % */
    WATER,
    /** mg/kg */
    HMF,
    /** Diastase number after Schade */
    DIASTASE,
    /** Fructose and glucose together, g/100 g */
    SUGAR_SUM,
    /** g/100 g */
    SUCROSE,
    /** Water-insoluble matter, g/100 g */
    INSOLUBLE,
    /** meq/kg */
    FREE_ACIDS,
    /** Electrical conductivity, mS/cm */
    CONDUCTIVITY,
}
