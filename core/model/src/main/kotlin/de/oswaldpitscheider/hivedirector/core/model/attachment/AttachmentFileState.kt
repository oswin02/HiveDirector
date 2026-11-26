package de.oswaldpitscheider.hivedirector.core.model.attachment

/** AT-05, AT-06: whether the file of an attachment is on this phone. */
enum class AttachmentFileState {
    LOADED,
    LOADING,
    DAMAGED,

    /** AT-14: outside the loading period; a tap loads the file. */
    ON_REQUEST,
}
