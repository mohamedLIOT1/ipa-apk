/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.core.jam

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Six-character room codes shared verbally / by text. Codes are opaque keys used
 * to name a jam room on the room server — they carry no connection details.
 *
 * The alphabet excludes look-alike characters (I, O, 0, 1) so codes are easy to
 * read aloud and retype.
 */
object JamRoomCode {
    const val LENGTH = 4
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    /** Generates a Rivo-compatible `JAM-XXXX` room code. */
    @OptIn(ExperimentalUuidApi::class)
    fun generate(): String {
        val bytes = Uuid.random().toByteArray()
        val suffix = buildString(LENGTH) {
            repeat(LENGTH) { append(ALPHABET[bytes[it].toInt() and 31]) }
        }
        return "JAM-$suffix"
    }

    @OptIn(ExperimentalUuidApi::class)
    fun newClientKey(): String = Uuid.random().toHexString() + Uuid.random().toHexString()

    /** Uppercases, strips whitespace, and keeps letters, digits, and dashes. */
    fun normalize(input: String): String = input
        .trim()
        .uppercase()
        .filter { it.isLetterOrDigit() || it == '-' }
        .take(16)

    fun isValid(code: String): Boolean =
        code.length in 4..16 && code.all { it.isLetterOrDigit() || it == '-' }
}