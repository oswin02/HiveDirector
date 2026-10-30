package de.oswaldpitscheider.hivedirector.core.model.validation

/** Why an input was rejected. The UI maps each entry to a message; domain code never returns text. */
enum class ValidationError {
    NAME_MISSING,
    COORDINATES_INCOMPLETE,
    LATITUDE_OUT_OF_RANGE,
    LONGITUDE_OUT_OF_RANGE,
    HIVE_NUMBER_MISSING,
    HIVE_NUMBER_TOO_LONG,
    HIVE_NUMBER_CONTAINS_PIPE,
    /** HM-12: another live hive on this device has the same number, ignoring case. */
    HIVE_NUMBER_TAKEN,
    /** HM-16: the hive has an open placement, so it cannot be retired or deleted. */
    HIVE_OCCUPIED,
    INSPECTION_INTERVAL_OUT_OF_RANGE,
    QUEEN_YEAR_OUT_OF_RANGE,
    DATE_IN_FUTURE,
    END_BEFORE_START,
    STRENGTH_OUT_OF_RANGE,
    FOOD_STORES_OUT_OF_RANGE,
    BROOD_FRAMES_OUT_OF_RANGE,
    PRODUCT_MISSING,
    WITHDRAWAL_DAYS_MISSING,
    WITHDRAWAL_DAYS_NEGATIVE,
    BATCH_CODE_MISSING,
    AMOUNT_INVALID_FORMAT,
    AMOUNT_TOO_MANY_DECIMALS,
    AMOUNT_NOT_POSITIVE,
    AMOUNT_TOO_LARGE,
    TITLE_MISSING,
}
