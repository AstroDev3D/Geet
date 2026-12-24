package com.example.ui.openui

/**
 * Lightweight, Kotlin 2.2-compatible OpenUI Lang parser and typed node model inspired by
 * https://github.com/thesysdev/openui (`OpenUI Lang` & `com.openui:openui-compose`).
 *
 * OpenUI Lang expresses structured UI trees compactly using positional component calls
 * (e.g., `root = BentoGrid(StatTile("Tracks", "42", "music"), ...)`), enabling up to ~67%
 * fewer tokens than verbose JSON and progressive streaming rendering in Jetpack Compose.
 *
 * This module ships zero external dependency conflicts with AGP 9.1.1 / Kotlin 2.2.10 while
 * exposing a clean action/node contract compatible with migrating to `com.openui:openui-compose`
 * once the project toolchain advances to Kotlin 2.4+.
 */
sealed class OpenUINode {
    data class Component(
        val name: String,
        val args: List<OpenUINode> = emptyList(),
    ) : OpenUINode()

    data class TextValue(val value: String) : OpenUINode()
    data class NumberValue(val value: Double) : OpenUINode()
    data class BoolValue(val value: Boolean) : OpenUINode()
    data object NullValue : OpenUINode()
}

sealed class OpenUIAction {
    data class Navigate(val route: String) : OpenUIAction()
    data class Command(val name: String) : OpenUIAction()
}

data class OpenUIDocument(
    val root: OpenUINode?,
    val bindings: Map<String, OpenUINode> = emptyMap(),
)

/**
 * Builds a structured OpenUI Lang script from real local library statistics.
 */
object GeetOpenUISchema {
    fun librarySnapshotScript(
        trackCount: Int,
        likedCount: Int,
        playlistCount: Int,
        losslessCount: Int,
        totalDurationLabel: String,
    ): String {
        val safeDuration = escape(totalDurationLabel)
        val losslessSubtitle = if (losslessCount > 0) {
            "$losslessCount lossless"
        } else {
            "Offline ready"
        }
        return buildString {
            appendLine("""tracks = StatTile("Library", "$trackCount", "$safeDuration", "library", "downloaded")""")
            appendLine("""liked = StatTile("Liked", "$likedCount", "Favorites", "heart", "liked")""")
            appendLine("""lists = StatTile("Playlists", "$playlistCount", "Collections", "playlist", "playlists")""")
            appendLine("""quality = StatTile("Audio", "${if (losslessCount > 0) "Hi-Res" else "Local"}", "${escape(losslessSubtitle)}", "sparkles", "downloaded")""")
            appendLine("""row1 = BentoRow(tracks, liked)""")
            appendLine("""row2 = BentoRow(lists, quality)""")
            appendLine("""root = Stack(row1, row2)""")
        }.trim()
    }

    private fun escape(raw: String): String =
        raw.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
}

/**
 * Parses a compact OpenUI Lang document into an [OpenUIDocument], resolving variable
 * references (`ident = Component(...)`) and tolerating partial/streaming trailing lines.
 */
object OpenUILangParser {
    fun parse(source: String): OpenUIDocument {
        val bindings = linkedMapOf<String, OpenUINode>()
        for (rawLine in source.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("//") || line.startsWith("#")) continue
            val eqIdx = findTopLevelEquals(line)
            if (eqIdx > 0) {
                val key = line.substring(0, eqIdx).trim()
                val expr = line.substring(eqIdx + 1).trim()
                val node = runCatching { Parser(expr, bindings).parseValue() }.getOrNull()
                if (key.isNotEmpty() && node != null) {
                    bindings[key] = node
                }
            }
        }
        val root = bindings["root"] ?: bindings.values.lastOrNull()
        return OpenUIDocument(root = root, bindings = bindings)
    }

    private fun findTopLevelEquals(line: String): Int {
        var inString = false
        var escaped = false
        var depth = 0
        for (i in line.indices) {
            val c = line[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\' && inString) {
                escaped = true
                continue
            }
            if (c == '"') {
                inString = !inString
                continue
            }
            if (inString) continue
            when (c) {
                '(' -> depth++
                ')' -> if (depth > 0) depth--
                '=' -> if (depth == 0) return i
            }
        }
        return -1
    }

    private class Parser(
        private val input: String,
        private val bindings: Map<String, OpenUINode>,
    ) {
        private var pos = 0

        fun parseValue(): OpenUINode {
            skipWhitespace()
            if (pos >= input.length) return OpenUINode.NullValue
            return when {
                input[pos] == '"' -> OpenUINode.TextValue(parseString())
                input[pos] == '-' || input[pos].isDigit() -> parseNumber()
                else -> parseIdentOrComponent()
            }
        }

        private fun parseString(): String {
            pos++ // opening quote
            val sb = StringBuilder()
            while (pos < input.length) {
                val c = input[pos++]
                if (c == '\\' && pos < input.length) {
                    val esc = input[pos++]
                    sb.append(
                        when (esc) {
                            'n' -> '\n'
                            't' -> '\t'
                            '"' -> '"'
                            '\\' -> '\\'
                            else -> esc
                        }
                    )
                } else if (c == '"') {
                    break
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): OpenUINode {
            val start = pos
            if (input[pos] == '-') pos++
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
            val num = input.substring(start, pos).toDoubleOrNull() ?: 0.0
            return OpenUINode.NumberValue(num)
        }

        private fun parseIdentOrComponent(): OpenUINode {
            val start = pos
            while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_' || input[pos] == '.')) {
                pos++
            }
            val ident = input.substring(start, pos)
            skipWhitespace()
            if (pos < input.length && input[pos] == '(') {
                pos++ // '('
                val args = mutableListOf<OpenUINode>()
                skipWhitespace()
                while (pos < input.length && input[pos] != ')') {
                    args.add(parseValue())
                    skipWhitespace()
                    if (pos < input.length && input[pos] == ',') {
                        pos++
                        skipWhitespace()
                    } else {
                        break
                    }
                }
                if (pos < input.length && input[pos] == ')') pos++
                return OpenUINode.Component(name = ident, args = args)
            }
            return when (ident) {
                "true" -> OpenUINode.BoolValue(true)
                "false" -> OpenUINode.BoolValue(false)
                "null" -> OpenUINode.NullValue
                else -> bindings[ident] ?: OpenUINode.TextValue(ident)
            }
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }
    }
}
