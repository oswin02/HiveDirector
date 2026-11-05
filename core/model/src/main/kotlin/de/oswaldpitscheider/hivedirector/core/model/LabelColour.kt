package de.oswaldpitscheider.hivedirector.core.model

/** HT-10, QR-37: the palette of label colours, stored by a stable code (ADR 0047). [rgb] is 0xRRGGBB. */
enum class LabelColour(override val code: String, val rgb: Int) : StableCode {
    BLUE("BLUE", 0x2F6FDE),
    GREEN("GREEN", 0x2E9B4F),
    RED("RED", 0xD64541),
    PURPLE("PURPLE", 0x8E5AC8),
    ORANGE("ORANGE", 0xE8892B),
    PINK("PINK", 0xD9548F),
    TEAL("TEAL", 0x1A9A9A),
    BROWN("BROWN", 0x8B5E3C),
    OLIVE("OLIVE", 0x8A9A2B),
    GREY("GREY", 0x6F7782),
    ;

    companion object {
        fun fromCode(code: String): LabelColour? = stableCodeOf<LabelColour>(code)
    }
}
