package dev.fernandojose.rachaconta.data

const val MAX_NAME_LENGTH = 100
const val MAX_DESCRIPTION_LENGTH = 100

fun String.characterCount(): Int = codePointCount(0, length)

fun isTextEditAllowed(previous: String, proposed: String, maxLength: Int): Boolean =
    proposed.characterCount() <= maxLength ||
        (previous.characterCount() > maxLength &&
            proposed.characterCount() < previous.characterCount())
