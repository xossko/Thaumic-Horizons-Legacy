package horizonslegacy.vat;

/** What a vat is busy with. */
public enum VatMode {
    /** Heals whoever is in it, or waits. */
    IDLE,
    /** Grows a creature from a sample. */
    GROWING,
    /** Works an infusion on the creature or on the body in it. */
    INFUSING,
    /** Turns a corpse effigy into a living body. */
    EFFIGY,
    /** Holds a finished body without a soul. */
    BODY;

    public static VatMode byNumber(int number) {
        return number >= 0 && number < values().length ? values()[number] : IDLE;
    }
}
