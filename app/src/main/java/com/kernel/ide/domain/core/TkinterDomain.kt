package com.kernel.ide.domain.core

/**
 * Pure Kotlin model & lightweight AST-free parser for Python tkinter GUI scripts so Kernel
 * can render interactive native window previews directly in-app without an X11 display server.
 */
object TkinterDomain {

    enum class TkWidgetKind {
        LABEL,
        ENTRY,
        BUTTON,
        CHECKBUTTON,
        TEXT_AREA,
        SCALE,
    }

    data class TkWidget(
        val id: String,
        val varName: String,
        val kind: TkWidgetKind,
        val text: String = "",
        val placeholder: String = "",
        val boundVar: String? = null,
        val commandName: String? = null,
        val minValue: Float = 0f,
        val maxValue: Float = 100f,
        val initialValue: Float = 50f,
        val initialChecked: Boolean = false,
    )

    data class TkButtonAction(
        val functionName: String,
        val labelUpdates: Map<String, String> = emptyMap(),
        val varUpdates: Map<String, String> = emptyMap(),
        val messageboxTitle: String? = null,
        val messageboxBody: String? = null,
        val printMessage: String? = null,
    )

    data class TkWindowSpec(
        val sessionId: String,
        val title: String,
        val widthPx: Int = 420,
        val heightPx: Int = 340,
        val scriptName: String = "gui_app.py",
        val widgets: List<TkWidget> = emptyList(),
        val actions: Map<String, TkButtonAction> = emptyMap(),
        val initialVars: Map<String, String> = emptyMap(),
    )

    private val TITLE_REGEX = Regex("""\b\w+\.title\(\s*['"]([^'"]*)['"]\s*\)""")
    private val GEOMETRY_REGEX = Regex("""\b\w+\.geometry\(\s*['"](\d+)x(\d+)[^'"]*['"]\s*\)""")
    private val STRING_VAR_REGEX = Regex("""(\w+)\s*=\s*(?:tk\.)?StringVar\(\s*(?:value\s*=\s*['"]([^'"]*)['"])?""")
    private val BOOL_VAR_REGEX = Regex("""(\w+)\s*=\s*(?:tk\.)?BooleanVar\(\s*(?:value\s*=\s*(True|False))?""")
    private val WIDGET_ASSIGN_REGEX = Regex(
        """^\s*(\w+)\s*=\s*(?:tk\.|ttk\.)?(Label|Entry|Button|Checkbutton|Text|Scale)\((.*)\)\s*$""",
    )
    private val INLINE_WIDGET_REGEX = Regex(
        """^\s*(?:tk\.|ttk\.)?(Label|Entry|Button|Checkbutton|Text|Scale)\((.*)\)\.(?:pack|grid|place)\(""",
    )
    private val TEXT_ARG_REGEX = Regex("""\btext\s*=\s*['"]([^'"]*)['"]""")
    private val TEXTVAR_ARG_REGEX = Regex("""\btextvariable\s*=\s*(\w+)""")
    private val VAR_ARG_REGEX = Regex("""\bvariable\s*=\s*(\w+)""")
    private val CMD_ARG_REGEX = Regex("""\bcommand\s*=\s*(?:lambda\s*:\s*)?(\w+)""")
    private val FROM_ARG_REGEX = Regex("""\bfrom_\s*=\s*(-?\d+(?:\.\d+)?)""")
    private val TO_ARG_REGEX = Regex("""\bto\s*=\s*(-?\d+(?:\.\d+)?)""")
    private val DEF_REGEX = Regex("""^def\s+(\w+)\s*\(""")
    private val CONFIG_TEXT_REGEX = Regex("""(\w+)\.(?:config|configure)\([^)]*\btext\s*=\s*f?['"]([^'"]*)['"]""")
    private val VAR_SET_REGEX = Regex("""(\w+)\.set\(\s*f?['"]([^'"]*)['"]\s*\)""")
    private val MSGBOX_REGEX = Regex(
        """messagebox\.(?:showinfo|showwarning|showerror)\(\s*['"]([^'"]*)['"]\s*,\s*f?['"]([^'"]*)['"]""",
    )
    private val PRINT_REGEX = Regex("""\bprint\(\s*f?['"]([^'"]*)['"]""")

    fun parseTkinterProgram(
        sessionId: String,
        scriptName: String,
        sourceCode: String,
    ): TkWindowSpec {
        val title = TITLE_REGEX.find(sourceCode)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
            ?: scriptName.substringBeforeLast('.')
        val geoMatch = GEOMETRY_REGEX.find(sourceCode)
        val widthPx = geoMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(240, 800) ?: 420
        val heightPx = geoMatch?.groupValues?.get(2)?.toIntOrNull()?.coerceIn(200, 720) ?: 340

        val initialVars = LinkedHashMap<String, String>()
        STRING_VAR_REGEX.findAll(sourceCode).forEach { match ->
            initialVars[match.groupValues[1]] = match.groupValues[2]
        }
        BOOL_VAR_REGEX.findAll(sourceCode).forEach { match ->
            initialVars[match.groupValues[1]] = if (match.groupValues[2] == "True") "true" else "false"
        }

        val widgets = mutableListOf<TkWidget>()
        val lines = sourceCode.lines()
        lines.forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("#")) return@forEachIndexed

            val assignMatch = WIDGET_ASSIGN_REGEX.find(rawLine)
            val inlineMatch = if (assignMatch == null) INLINE_WIDGET_REGEX.find(rawLine) else null

            val varName: String
            val className: String
            val args: String
            when {
                assignMatch != null -> {
                    varName = assignMatch.groupValues[1]
                    className = assignMatch.groupValues[2]
                    args = assignMatch.groupValues[3]
                }
                inlineMatch != null -> {
                    varName = "widget_$index"
                    className = inlineMatch.groupValues[1]
                    args = inlineMatch.groupValues[2]
                }
                else -> return@forEachIndexed
            }

            val kind = when (className) {
                "Label" -> TkWidgetKind.LABEL
                "Entry" -> TkWidgetKind.ENTRY
                "Button" -> TkWidgetKind.BUTTON
                "Checkbutton" -> TkWidgetKind.CHECKBUTTON
                "Text" -> TkWidgetKind.TEXT_AREA
                "Scale" -> TkWidgetKind.SCALE
                else -> return@forEachIndexed
            }

            val labelText = TEXT_ARG_REGEX.find(args)?.groupValues?.get(1).orEmpty()
            val boundVar = TEXTVAR_ARG_REGEX.find(args)?.groupValues?.get(1)
                ?: VAR_ARG_REGEX.find(args)?.groupValues?.get(1)
            val commandName = CMD_ARG_REGEX.find(args)?.groupValues?.get(1)
            val minVal = FROM_ARG_REGEX.find(args)?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
            val maxVal = TO_ARG_REGEX.find(args)?.groupValues?.get(1)?.toFloatOrNull() ?: 100f
            val checked = boundVar?.let { initialVars[it] == "true" } ?: false

            widgets += TkWidget(
                id = "${varName}_$index",
                varName = varName,
                kind = kind,
                text = labelText.ifEmpty {
                    when (kind) {
                        TkWidgetKind.BUTTON -> "Run Action"
                        TkWidgetKind.CHECKBUTTON -> "Enable option"
                        TkWidgetKind.LABEL -> boundVar?.let { initialVars[it] }.orEmpty()
                        else -> ""
                    }
                },
                placeholder = if (kind == TkWidgetKind.ENTRY) "Type value…" else "",
                boundVar = boundVar,
                commandName = commandName,
                minValue = minVal,
                maxValue = if (maxVal <= minVal) minVal + 100f else maxVal,
                initialValue = (minVal + maxVal) / 2f,
                initialChecked = checked,
            )
        }

        val actions = parseHandlerFunctions(lines)

        // Provide a calm fallback label when a script calls Tk() with no parsed widgets yet
        val finalWidgets = if (widgets.isEmpty()) {
            listOf(
                TkWidget(
                    id = "default_status_label",
                    varName = "status_label",
                    kind = TkWidgetKind.LABEL,
                    text = "Window active — $title",
                ),
            )
        } else {
            widgets
        }

        return TkWindowSpec(
            sessionId = sessionId,
            title = title,
            widthPx = widthPx,
            heightPx = heightPx,
            scriptName = scriptName,
            widgets = finalWidgets,
            actions = actions,
            initialVars = initialVars,
        )
    }

    private fun parseHandlerFunctions(lines: List<String>): Map<String, TkButtonAction> {
        val actions = LinkedHashMap<String, TkButtonAction>()
        var currentFn: String? = null
        var labelUpdates = LinkedHashMap<String, String>()
        var varUpdates = LinkedHashMap<String, String>()
        var msgTitle: String? = null
        var msgBody: String? = null
        var printMsg: String? = null

        fun flush() {
            val fn = currentFn ?: return
            actions[fn] = TkButtonAction(
                functionName = fn,
                labelUpdates = labelUpdates.toMap(),
                varUpdates = varUpdates.toMap(),
                messageboxTitle = msgTitle,
                messageboxBody = msgBody,
                printMessage = printMsg,
            )
            currentFn = null
            labelUpdates = LinkedHashMap()
            varUpdates = LinkedHashMap()
            msgTitle = null
            msgBody = null
            printMsg = null
        }

        for (line in lines) {
            val defMatch = DEF_REGEX.find(line)
            if (defMatch != null) {
                flush()
                currentFn = defMatch.groupValues[1]
                continue
            }
            if (currentFn != null && line.isNotBlank() && !line.startsWith(" ") && !line.startsWith("\t")) {
                flush()
                continue
            }
            if (currentFn == null) continue

            CONFIG_TEXT_REGEX.find(line)?.let { match ->
                labelUpdates[match.groupValues[1]] = match.groupValues[2]
            }
            VAR_SET_REGEX.find(line)?.let { match ->
                varUpdates[match.groupValues[1]] = match.groupValues[2]
            }
            MSGBOX_REGEX.find(line)?.let { match ->
                msgTitle = match.groupValues[1]
                msgBody = match.groupValues[2]
            }
            if (printMsg == null) {
                PRINT_REGEX.find(line)?.let { match ->
                    printMsg = match.groupValues[1]
                }
            }
        }
        flush()
        return actions
    }
}
