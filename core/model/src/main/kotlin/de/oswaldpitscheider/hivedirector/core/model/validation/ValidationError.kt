package de.oswaldpitscheider.hivedirector.core.model.validation

/** Why an input was rejected. The UI maps each entry to a message; domain code never returns text. */
enum class ValidationError {
    NAME_MISSING,
    /** WA-01: a person's name has at most 60 characters, an own hive type's 40 (HT-04). */
    NAME_TOO_LONG,
    /** HT-04: another live own hive type has this name, ignoring case. */
    OWN_TYPE_NAME_TAKEN,
    /** HT-06: a live hive has this own type. */
    OWN_TYPE_IN_USE,
    /** HT-01: a hive has a predefined or an own type, not both. */
    HIVE_TWO_TYPES,
    /** WA-03: a task names a colony or an apiary, not both. */
    TOO_MANY_SUBJECTS,
    /** WA-23: the task form names a kind to be about, but nothing of that kind is chosen. */
    SUBJECT_MISSING,
    COORDINATES_INCOMPLETE,
    LATITUDE_OUT_OF_RANGE,
    LONGITUDE_OUT_OF_RANGE,
    HIVE_NUMBER_MISSING,
    HIVE_NUMBER_TOO_LONG,
    HIVE_NUMBER_CONTAINS_PIPE,
    /** HM-12: another live hive on this device has the same number, ignoring case. */
    HIVE_NUMBER_TAKEN,
    /** HM-16: the hive has an open placement, so it cannot be retired or deleted. HM-31: no colony can be placed in it. */
    HIVE_OCCUPIED,
    /** HM-31: no colony can be placed in a retired hive. */
    HIVE_RETIRED,
    /** The hive does not exist or is deleted. */
    HIVE_NOT_FOUND,
    /** QR-25: a hive with this UUID exists already, live or deleted. */
    HIVE_EXISTS,
    /** HM-37: only active colonies can be placed in a hive. */
    COLONY_NOT_ACTIVE,
    /** HM-32: the colony already has an open placement. */
    COLONY_ALREADY_PLACED,
    /** HM-38: the placement would overlap another placement of the same hive or colony. */
    PLACEMENT_OVERLAPS,
    /** WA-12: a migration date before the start of a hive's current stay. */
    STAY_OVERLAPS,
    /** A move needs an open placement to close. */
    COLONY_NOT_PLACED,
    /** The referenced colony does not exist or is deleted. */
    COLONY_NOT_FOUND,
    /** The referenced harvest batch does not exist or is deleted. */
    BATCH_NOT_FOUND,
    /** HV-02: another live batch on this device has the same code, ignoring case. */
    BATCH_CODE_TAKEN,
    INSPECTION_INTERVAL_OUT_OF_RANGE,
    /** RM-03: a season cannot start on 29 February (ADR 0016). */
    SEASON_START_INVALID,
    /** RM-03: another season period starts on the same day. */
    SEASON_START_TAKEN,

    /** RM-41: every season period is a winter rest. */
    SEASON_NEEDS_DAYS,
    QUEEN_YEAR_OUT_OF_RANGE,
    /** BT-09: fewer than one cell tested. */
    NEEDLE_CELLS_TESTED_INVALID,
    /** BT-09: cleared cells below 0 or above the cells tested. */
    NEEDLE_CELLS_CLEARED_OUT_OF_RANGE,
    /** BT-10: the weight with bees is not above 0, or the empty weight is below 0. */
    SUGAR_WEIGHT_INVALID,
    /** BT-10: the weight with bees is below the empty weight. */
    SUGAR_GROSS_BELOW_EMPTY,
    /** BT-10: fewer than 0 mites. */
    SUGAR_MITES_INVALID,
    DATE_IN_FUTURE,
    END_BEFORE_START,
    STRENGTH_OUT_OF_RANGE,
    FOOD_STORES_OUT_OF_RANGE,
    /** BT-06: the year of an assessment outside 2000 to the current year. */
    ASSESSMENT_YEAR_OUT_OF_RANGE,
    /** BT-06: a number of bee streets outside 0 to 30. */
    ASSESSMENT_STREETS_OUT_OF_RANGE,
    /** BT-06: the colony has an assessment of this year already. */
    ASSESSMENT_YEAR_TAKEN,
    /** CF-04: a split and a merge need the mother colony. */
    FORMATION_MOTHER_MISSING,
    /** CF-04: a number of combs outside 0 to 30. */
    FORMATION_FRAMES_OUT_OF_RANGE,
    /** CF-04: the source of a purchase has more than 60 characters. */
    FORMATION_SOURCE_TOO_LONG,
    /** CF-06: a queen was given but none is named and none is made. */
    FORMATION_QUEEN_MISSING,
    /** CF-07: a merge is formed with `merge`, not with `form`. */
    FORMATION_KIND_IS_MERGE,
    /** CF-08: a colony cannot be merged into itself. */
    FORMATION_MERGE_SAME_COLONY,
    /** CF-08: `merge` takes the kind MERGE only. */
    FORMATION_KIND_NOT_MERGE,
    /** CF-05: the new colony needs a hive, an existing one or a new one. */
    FORMATION_HIVE_MISSING,
    /** KO-01: a sample with fewer than one individual. */
    KOERUNG_SAMPLE_INVALID,
    /** KO-02: a cubital or hantel index below 0, or a discoidal shift outside -1 to +1. */
    KOERUNG_MEAN_OUT_OF_RANGE,
    /** KO-02: a count below 0. */
    KOERUNG_COUNT_NEGATIVE,
    /** KO-02: the counts of a trait add up to more than the individuals of its sample. */
    KOERUNG_COUNTS_EXCEED_SAMPLE,
    /** BT-01: a breeding trait outside 1 to 4 in steps of 0.5. */
    TRAIT_OUT_OF_RANGE,

    /** CB-02: combs or boxes given or taken outside −30 to +30. */
    COMB_CHANGE_OUT_OF_RANGE,

    /** CB-02: every row at 0 and no drone brood cut. */
    COMB_CHANGE_EMPTY,

    /** FD-04: a feeding without a feed. */
    FEED_MISSING,

    /** FD-04: an amount of 0 or less, above 100 or with more than two decimals. */
    FEEDING_AMOUNT_INVALID,

    /** FD-04: a product of more than 40 characters. */
    FEEDING_PRODUCT_TOO_LONG,

    /** CA-01: a title of more than 60 characters. */
    EVENT_TITLE_TOO_LONG,

    /** CA-01: an end date more than 366 days after the start date. */
    EVENT_TOO_LONG,

    /** CB-04: the days until the task to cut drone brood are not 1 to 60. */
    REMINDER_DAYS_OUT_OF_RANGE,
    BROOD_FRAMES_OUT_OF_RANGE,
    PRODUCT_MISSING,
    WITHDRAWAL_DAYS_MISSING,
    WITHDRAWAL_DAYS_NEGATIVE,
    BATCH_CODE_MISSING,
    AMOUNT_INVALID_FORMAT,
    AMOUNT_TOO_MANY_DECIMALS,
    AMOUNT_NOT_POSITIVE,
    AMOUNT_TOO_LARGE,

    /** HV-20: the weight of a comb has at most two decimals. */
    WEIGHT_TOO_MANY_DECIMALS,
    TITLE_MISSING,

    /** TP-02: the length of a treatment template is 1 to 60 days. */
    LENGTH_DAYS_OUT_OF_RANGE,

    /** TP-03: a task template is due in 0 to 365 days. */
    DUE_IN_DAYS_OUT_OF_RANGE,

    /** TP-04: an inspection template holds at least one value or notes. */
    INSPECTION_TEMPLATE_EMPTY,

    /** TP-01: another live template has this name, ignoring case. */
    TEMPLATE_NAME_TAKEN,

    /** TP-01: the kind of a template does not change after saving. */
    TEMPLATE_KIND_CHANGED,

    /** QR-11, QR-40: label sides 40–200 mm, margin and gap 0–50 mm. */
    LABEL_WIDTH_OUT_OF_RANGE,
    LABEL_HEIGHT_OUT_OF_RANGE,
    LABEL_MARGIN_OUT_OF_RANGE,
    LABEL_GAP_OUT_OF_RANGE,
    /** QR-14: not even one label fits on an A4 page. */
    LABELS_DO_NOT_FIT,
    /** QR-19: the range of numbers is empty, reversed or negative. */
    LABEL_RANGE_INVALID,
    /** QR-19: more labels than can be printed at once. */
    LABEL_RANGE_TOO_LARGE,
    NUMBER_INVALID_FORMAT,

    /** HV-13: neither combs nor an amount in kg. */
    REMOVAL_AMOUNT_MISSING,

    /** HV-13: the combs are 1 to 99. */
    COMBS_OUT_OF_RANGE,

    /** HV-22: a removal chosen for an extraction is not there, or belongs to another extraction. */
    REMOVAL_NOT_AVAILABLE,

    /** HV-26: another live container has this name. */
    CONTAINER_NAME_TAKEN,

    /** HV-26: a batch can only name a container that is free. */
    CONTAINER_NOT_FREE,

    /** HT-13: a label size needs both sides, or none. */
    LABEL_SIZE_INCOMPLETE,

    /** HT-14: a prefix has at most 10 characters. */
    PREFIX_TOO_LONG,

    /** HT-14: a prefix contains no `|` (HM-11). */
    PREFIX_INVALID,

    /** HV-28: another live container type has this name. */
    CONTAINER_TYPE_NAME_TAKEN,

    /** HV-28: a container type that a live container has cannot be deleted. */
    CONTAINER_TYPE_IN_USE,

    /** AT-01: a photo belongs to exactly one inspection, a receipt to exactly one purchase. */
    ATTACHMENT_OWNER_INVALID,

    /** AT-04: the hash is 64 lowercase hexadecimal characters. */
    ATTACHMENT_HASH_INVALID,

    /** AT-03: only JPEG and PDF; a photo is always a JPEG. */
    ATTACHMENT_TYPE_NOT_ALLOWED,

    /** AT-03: a PDF is at most 10 MB. */
    ATTACHMENT_TOO_LARGE,

    /** PH-01, TR-02: an inspection holds at most 10 photos, a purchase at most 5 receipts. */
    TOO_MANY_ATTACHMENTS,

    /** TT-02: a time entry needs an activity. */
    ACTIVITY_MISSING,

    /** TT-01: a time entry lasts 1 to 1440 minutes. */
    DURATION_OUT_OF_RANGE,

    /** VL-02: a trip needs a vehicle. */
    VEHICLE_MISSING,

    /** VL-03: the distance is at least 1 km. */
    DISTANCE_INVALID,

    /** VL-03: the odometer readings are given both or none. */
    READINGS_INCOMPLETE,

    /** HQ-03: a number field has more decimals than allowed. */
    NUMBER_TOO_MANY_DECIMALS,

    /** HQ-03: an analysis needs at least one value. */
    ANALYSIS_EMPTY,

    /** HQ-17: a water content is from 5 to 40 %. */
    WATER_OUT_OF_RANGE,

    /** HQ-07: a filling has at least one jar. */
    JARS_INVALID,

    /** HQ-07: label numbers are whole numbers from 1. */
    LABEL_NUMBERS_INVALID,

    /** HQ-07: label numbers are given both or none. */
    LABEL_NUMBERS_INCOMPLETE,

    /** HQ-07: the first label number is not above the last. */
    LABEL_NUMBERS_ORDER,

    /** HQ-07: the jar size is whole grams greater than 0. */
    JAR_SIZE_INVALID,

    /** SA-10: a correction is jars of a size or loose grams, exactly one of them and not zero. */
    CORRECTION_AMOUNT_INVALID,

    /** HQ-09: a temperature is a whole number from 20 to 100 °C. */
    TEMPERATURE_OUT_OF_RANGE,

    /** HQ-13: a cleaning cleans or checks at least one item. */
    CLEANING_EMPTY,

    /** HQ-13: the cleaning agent is 1 to 60 characters when something was cleaned. */
    AGENT_INVALID,

    /** AC-01: a contact needs a phone number. */
    PHONE_MISSING,

    /** AC-01: a phone number holds at least 3 digits and only digits, spaces and `+ - ( ) /`, at most 30 characters. */
    PHONE_INVALID,
    /** ST-02: an item needs a kind and a unit. */
    KIND_MISSING,
    UNIT_MISSING,

    /** ST-01: the place of an item has at most 60 characters. */
    PLACE_TOO_LONG,

    /** ST-03: a quantity in pieces is a whole number. */
    QUANTITY_NOT_WHOLE,

    /** ST-05: a booking of nothing changes nothing. */
    QUANTITY_ZERO,

    /** ST-03: a quantity is missing. */
    AMOUNT_MISSING,

    /** ST-01: another live item has this name, ignoring case. */
    STOCK_NAME_TAKEN,

    /** ST-02: the kind and the unit of an item do not change after its first booking. */
    STOCK_KIND_LOCKED,

    /** ST-05, ST-06: the stock item does not exist or is deleted. */
    STOCK_ITEM_NOT_FOUND,

    /** ST-06: a filling names a jar, lid or label item of another kind. */
    STOCK_ITEM_KIND_MISMATCH,
    /** MO-04: a VAT rate is from 0 to 100 percent. */
    VAT_OUT_OF_RANGE,

    /** MO-01: the description of a booking has at most 60 characters. */
    DESCRIPTION_TOO_LONG,

    /** MO-02: a booking needs a category. */
    CATEGORY_MISSING,

    /** MO-02: income has the categories of income, expenses those of expenses. */
    CATEGORY_TYPE_MISMATCH,

    /** MO-03: another live subcategory of the category has this name, ignoring case. */
    SUBCATEGORY_NAME_TAKEN,

    /** MO-03: a booking names a subcategory of its own category only, and one that exists. */
    SUBCATEGORY_INVALID,

    /** MO-08: only an expense of the categories material, feed or treatment books into the stock. */
    EXPENSE_STOCK_NOT_ALLOWED,

    /** ST-12: a booking that an expense made is changed and deleted with the expense, not on its own. */
    STOCK_BOOKING_FROM_EXPENSE,
    /** SA-01, SA-03: a price is from 0 to 999999,99 euro. */
    PRICE_INVALID,

    /** SA-02: the address of a customer has at most 200 characters. */
    ADDRESS_TOO_LONG,

    /** SA-03: a line needs a product. */
    SALE_LINE_PRODUCT_MISSING,

    /** SA-03, SA-05: a line needs a batch. */
    SALE_LINE_BATCH_MISSING,

    /** SA-03: jars for a product with a jar size, grams for loose honey, at least one. */
    SALE_QUANTITY_INVALID,

    /** SA-03: a sale needs at least one line. */
    SALE_EMPTY,

    /** SA-02, SA-03: the customer does not exist or is deleted. */
    CUSTOMER_NOT_FOUND,

    /** SA-03: the product does not exist or is deleted. */
    PRODUCT_NOT_FOUND,

    /** SA-01: another live product has this name, ignoring case. */
    PRODUCT_NAME_TAKEN,
    /** QN-01: a queen needs a year or a stud-book number. */
    QUEEN_YEAR_OR_NUMBER_MISSING,
    /** QN-01: a stud-book number has at most 30 characters. */
    QUEEN_NUMBER_TOO_LONG,
    /** QN-01, QN-05 to QN-07: line, mother, father and mating station have at most 60 characters each. */
    QUEEN_TEXT_TOO_LONG,
    /** QN-04: another live queen has this stud-book number, ignoring case and spaces. */
    QUEEN_NUMBER_TAKEN,
    /** QN-05: the mother is an own queen or a text, not both; QN-06 the same for the father. */
    QUEEN_MOTHER_TWICE,
    QUEEN_FATHER_TWICE,
    /** QN-05: a queen cannot be her own mother or the mother of one of her ancestors. */
    QUEEN_MOTHER_CYCLE,
    /** The queen does not exist or is deleted. */
    QUEEN_NOT_FOUND,
    /** QN-10: the queen heads this colony already. */
    QUEEN_ALREADY_ASSIGNED,
    /** QN-10, QN-13: the colony has no queen whose assignment could be ended. */
    QUEEN_NOT_ASSIGNED,
    /** RS-01: a rearing series needs a name. */
    REARING_NAME_MISSING,
    /** RS-01: the name of a series has at most 40 characters. */
    REARING_NAME_TOO_LONG,
    /** RS-01: the breeder queen is an own queen or a text, not both. */
    REARING_BREEDER_BOTH,
    /** RS-01: the text of a breeder queen from outside has at most 60 characters. */
    REARING_BREEDER_TOO_LONG,
    /** RS-01: the number of larvae grafted is 1 to 500. */
    REARING_GRAFTED_OUT_OF_RANGE,
    /** RS-12: accepted cells are 0 or more and not more than the larvae grafted. */
    REARING_ACCEPTED_OUT_OF_RANGE,
    /** RS-12: capped cells are 0 or more and not more than the nearest earlier number entered. */
    REARING_CAPPED_OUT_OF_RANGE,
    /** RS-12: hatched queens are 0 or more and not more than the nearest earlier number entered. */
    REARING_HATCHED_OUT_OF_RANGE,
    /** RS-12: laying queens are 0 or more and not more than the nearest earlier number entered. */
    REARING_LAYING_OUT_OF_RANGE,
    /** RS-05: the day of a step is -60 to +60. */
    REARING_DAY_OUT_OF_RANGE,
    /** RS-01: a newly chosen starter is an active colony. */
    REARING_STARTER_NOT_ACTIVE,
    /** RS-01: a newly chosen finisher is an active colony. */
    REARING_FINISHER_NOT_ACTIVE,
    /** RS-14: a mating nuc has a hive or a free number; at least one nuc is added. */
    REARING_NUC_MISSING,
    /** RS-14: a mating nuc has not both. */
    REARING_NUC_HIVE_AND_NUMBER,
    /** RS-14: a free number has up to 20 characters. */
    REARING_NUC_NUMBER_TOO_LONG,
    /** RS-14: a newly chosen hive is a hive of the type mating nuc. */
    REARING_NUC_HIVE_INVALID,
    /** RS-14: a hive is used once per series. */
    REARING_NUC_HIVE_USED,
    /** RS-14: a free number is used once per series. */
    REARING_NUC_NUMBER_USED,
    /** RS-27: a newly chosen mating station exists. */
    REARING_STATION_MISSING,
    /** RS-17: 1 to 100 queens are made at once. */
    REARING_QUEENS_COUNT_OUT_OF_RANGE,
    /** RS-17: more queens than the number hatched minus those made. */
    REARING_QUEENS_MORE_THAN_HATCHED,
    /** RS-18: only a laying mating nuc gets a queen. */
    REARING_NUC_NOT_LAYING,
    /** RS-18: the mating nuc has its queen already. */
    REARING_NUC_HAS_QUEEN,
    /** RS-32: the colony has a queen already. */
    REARING_COLONY_HAS_QUEEN,
    /** RS-32: the rearing series of a queen cell no longer exists. */
    REARING_SERIES_MISSING,
    /** RS-23: a mating station has a name. */
    STATION_NAME_MISSING,
    /** RS-23: the name of a mating station has at most 60 characters. */
    STATION_NAME_TOO_LONG,
    /** RS-23: its number has at most 10 characters. */
    STATION_NUMBER_TOO_LONG,
    /** RS-23: its drone colony has at most 30 characters. */
    STATION_DRONE_COLONY_TOO_LONG,
    /** RS-23: the line has at most 60 characters. */
    STATION_DRONE_LINE_TOO_LONG,
    /** RS-23: the meeting point has at most 120 characters. */
    STATION_MEETING_POINT_TOO_LONG,
    /** RS-23: the fee per mating nuc is an amount of 0 or more. */
    STATION_FEE_INVALID,
    /** RS-24: the last day of the season is not before the first. */
    STATION_SEASON_END_BEFORE_START,
    /** RS-23: at most 4 weekly opening times. */
    STATION_TOO_MANY_OPENINGS,
    /** RS-23: at most 20 single opening dates. */
    STATION_TOO_MANY_DATES,
    /** RS-23: a weekly opening time has a begin and an end. */
    STATION_OPENING_INCOMPLETE,
    /** RS-24: a weekly opening time ends after it begins. */
    STATION_OPENING_END_NOT_AFTER,
    /** RS-23: a single opening date has a date, a begin and an end. */
    STATION_OPENING_DATE_INCOMPLETE,
    /** RS-24: a single opening date ends after it begins. */
    STATION_OPENING_DATE_END_NOT_AFTER,
}
