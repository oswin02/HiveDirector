package de.oswaldpitscheider.hivedirector.core.model

/** QR-49, ADR 0060: whether new labels can be read with any camera (a link) or with HiveDirector only (a short code). */
enum class LabelCodes {
    ANY_CAMERA,
    APP_ONLY,
}
