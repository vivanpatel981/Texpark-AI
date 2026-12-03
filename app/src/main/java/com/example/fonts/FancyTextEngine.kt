package com.example.fonts

enum class FancyCategory(val label: String) {
    ALL("All"),
    BOLD_SERIF("Bold & Serif"),
    SCRIPT("Script & Deco"),
    MODERN("Modern & Boxed"),
    EFFECTS("Effects")
}

data class FancyStyleResult(
    val id: String,
    val name: String,
    val category: FancyCategory,
    val output: String
)

data class SymbolGroup(
    val id: String,
    val title: String,
    val symbols: List<String>
)

object FancyTextEngine {
    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val DIGITS = "0123456789"

    private fun mapAlphaDigits(
        input: String,
        upper: List<String>?,
        lower: List<String>?,
        digits: List<String>? = null
    ): String {
        val sb = StringBuilder(input.length * 2)
        for (ch in input) {
            val uIdx = UPPER.indexOf(ch)
            if (uIdx >= 0 && upper != null && uIdx < upper.size) {
                sb.append(upper[uIdx])
                continue
            }
            val lIdx = LOWER.indexOf(ch)
            if (lIdx >= 0 && lower != null && lIdx < lower.size) {
                sb.append(lower[lIdx])
                continue
            }
            val dIdx = DIGITS.indexOf(ch)
            if (dIdx >= 0 && digits != null && dIdx < digits.size) {
                sb.append(digits[dIdx])
                continue
            }
            sb.append(ch)
        }
        return sb.toString()
    }

    private fun codePointRange(start: Int, count: Int): List<String> =
        (0 until count).map { String(Character.toChars(start + it)) }

    private fun combineMark(input: String, mark: Char): String {
        val sb = StringBuilder()
        for (ch in input) {
            sb.append(ch)
            if (!ch.isWhitespace()) sb.append(mark)
        }
        return sb.toString()
    }

    private fun mapFromChars(input: String, source: String, target: String): String {
        val sb = StringBuilder()
        for (ch in input) {
            val idx = source.indexOf(ch)
            sb.append(if (idx >= 0 && idx < target.length) target[idx] else ch)
        }
        return sb.toString()
    }

    private val boldSerifUpper = codePointRange(0x1D400, 26)
    private val boldSerifLower = codePointRange(0x1D41A, 26)
    private val boldSerifDigits = codePointRange(0x1D7CE, 10)

    private val italicSerifUpper = codePointRange(0x1D434, 26)
    private val italicSerifLower = listOf(
        "\uD835\uDC4E", "\uD835\uDC4F", "\uD835\uDC50", "\uD835\uDC51", "\uD835\uDC52",
        "\uD835\uDC53", "\uD835\uDC54", "\u210E", "\uD835\uDC56", "\uD835\uDC57",
        "\uD835\uDC58", "\uD835\uDC59", "\uD835\uDC5A", "\uD835\uDC5B", "\uD835\uDC5C",
        "\uD835\uDC5D", "\uD835\uDC5E", "\uD835\uDC5F", "\uD835\uDC60", "\uD835\uDC61",
        "\uD835\uDC62", "\uD835\uDC63", "\uD835\uDC64", "\uD835\uDC65", "\uD835\uDC66",
        "\uD835\uDC67"
    )

    private val boldItalicUpper = codePointRange(0x1D468, 26)
    private val boldItalicLower = codePointRange(0x1D482, 26)

    private val sansUpper = codePointRange(0x1D5A0, 26)
    private val sansLower = codePointRange(0x1D5BA, 26)
    private val sansDigits = codePointRange(0x1D7E2, 10)

    private val boldSansUpper = codePointRange(0x1D5D4, 26)
    private val boldSansLower = codePointRange(0x1D5EE, 26)
    private val boldSansDigits = codePointRange(0x1D7EC, 10)

    private val italicSansUpper = codePointRange(0x1D608, 26)
    private val italicSansLower = codePointRange(0x1D622, 26)

    private val boldItalicSansUpper = codePointRange(0x1D63C, 26)
    private val boldItalicSansLower = codePointRange(0x1D656, 26)

    private val scriptUpper = listOf(
        "\uD835\uDC9C", "\u212C", "\uD835\uDC9E", "\uD835\uDC9F", "\u2130", "\u2131",
        "\uD835\uDCA2", "\u210B", "\u2110", "\uD835\uDCA5", "\uD835\uDCA6", "\u2112",
        "\u2133", "\uD835\uDCA9", "\uD835\uDCAA", "\uD835\uDCAB", "\uD835\uDCAC",
        "\u211B", "\uD835\uDCAE", "\uD835\uDCAF", "\uD835\uDCB0", "\uD835\uDCB1",
        "\uD835\uDCB2", "\uD835\uDCB3", "\uD835\uDCB4", "\uD835\uDCB5"
    )
    private val scriptLower = listOf(
        "\uD835\uDCB6", "\uD835\uDCB7", "\uD835\uDCB8", "\uD835\uDCB9", "\u212F",
        "\uD835\uDCBB", "\u210A", "\uD835\uDCBD", "\uD835\uDCBE", "\uD835\uDCBF",
        "\uD835\uDCC0", "\uD835\uDCC1", "\uD835\uDCC2", "\uD835\uDCC3", "\u2134",
        "\uD835\uDCC5", "\uD835\uDCC6", "\uD835\uDCC7", "\uD835\uDCC8", "\uD835\uDCC9",
        "\uD835\uDCCA", "\uD835\uDCCB", "\uD835\uDCCC", "\uD835\uDCCD", "\uD835\uDCCE",
        "\uD835\uDCCF"
    )

    private val boldScriptUpper = codePointRange(0x1D4D0, 26)
    private val boldScriptLower = codePointRange(0x1D4EA, 26)

    private val frakturUpper = listOf(
        "\uD835\uDD04", "\uD835\uDD05", "\u212D", "\uD835\uDD07", "\uD835\uDD08",
        "\uD835\uDD09", "\uD835\uDD0A", "\u210C", "\u2111", "\uD835\uDD0D",
        "\uD835\uDD0E", "\uD835\uDD0F", "\uD835\uDD10", "\uD835\uDD11", "\uD835\uDD12",
        "\uD835\uDD13", "\uD835\uDD14", "\u211C", "\uD835\uDD16", "\uD835\uDD17",
        "\uD835\uDD18", "\uD835\uDD19", "\uD835\uDD1A", "\uD835\uDD1B", "\uD835\uDD1C",
        "\u2128"
    )
    private val frakturLower = codePointRange(0x1D51E, 26)

    private val boldFrakturUpper = codePointRange(0x1D56C, 26)
    private val boldFrakturLower = codePointRange(0x1D586, 26)

    private val doubleStruckUpper = listOf(
        "\uD835\uDD38", "\uD835\uDD39", "\u2102", "\uD835\uDD3B", "\uD835\uDD3C",
        "\uD835\uDD3D", "\uD835\uDD3E", "\u210D", "\uD835\uDD40", "\uD835\uDD41",
        "\uD835\uDD42", "\uD835\uDD43", "\uD835\uDD44", "\u2115", "\uD835\uDD46",
        "\u2119", "\u211A", "\u211D", "\uD835\uDD4A", "\uD835\uDD4B", "\uD835\uDD4C",
        "\uD835\uDD4D", "\uD835\uDD4E", "\uD835\uDD4F", "\uD835\uDD50", "\u2124"
    )
    private val doubleStruckLower = codePointRange(0x1D552, 26)
    private val doubleStruckDigits = codePointRange(0x1D7D8, 10)

    private val monoUpper = codePointRange(0x1D670, 26)
    private val monoLower = codePointRange(0x1D68A, 26)
    private val monoDigits = codePointRange(0x1D7F6, 10)

    private val circledUpper = codePointRange(0x24B6, 26)
    private val circledLower = codePointRange(0x24D0, 26)
    private val circledDigits = listOf("⓪", "①", "②", "③", "④", "⑤", "⑥", "⑦", "⑧", "⑨")

    private val negCircledUpper = codePointRange(0x1F150, 26)
    private val squaredUpper = codePointRange(0x1F130, 26)
    private val negSquaredUpper = codePointRange(0x1F170, 26)
    private val parenUpper = codePointRange(0x1F110, 26)
    private val parenLower = codePointRange(0x249C, 26)

    private val smallCapsSource = "abcdefghijklmnopqrstuvwxyz"
    private val smallCapsTarget = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ"

    private val fullwidthSource = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    private val fullwidthTarget = "ＡＢＣＤＥＦＧＨＩＪＫＬＭＮＯＰＱＲＳＴＵＶＷＸＹＺａｂｃｄｅｆｇｈｉｊｋｌｍｎｏｐｑｒｓｔｕｖｗｘｙｚ０１２３４５６７８９"

    private val superSource = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    private val superTarget = "ᴬᴮᶜᴰᴱᶠᴳᴴᴵᴶᴷᴸᴹᴺᴼᴾQᴿˢᵀᵁⱽᵂˣʸᶻᵃᵇᶜᵈᵉᶠᵍʰⁱʲᵏˡᵐⁿᵒᵖqʳˢᵗᵘᵛʷˣʸᶻ⁰¹²³⁴⁵⁶⁷⁸⁹"

    private val flipSource = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!?."
    private val flipTarget = "∀qƆpƎℲפHIſʞ˥WNOԀQɹS┴∩ΛMXʎZɐqɔpǝɟƃɥᴉɾʞlɯuodbɹsʇnʌʍxʎz0ƖᄅƐㄣϛ9ㄥ86¡¿˙"

    private val subSource = "AEHIJKLMNOPRSTUVXaeijkoruvx0123456789"
    private val subTarget = "ₐₑₕᵢⱼₖₗₘₙₒₚᵣₛₜᵤᵥₓₐₑᵢⱼₖₒᵣᵤᵥₓ₀₁₂₃₄₅₆₇₈₉"

    fun transformAll(rawInput: String): List<FancyStyleResult> {
        val text = rawInput.ifBlank { "Texpark AI Studio" }
        val boldSans = mapAlphaDigits(text, boldSansUpper, boldSansLower, boldSansDigits)
        val boldSerif = mapAlphaDigits(text, boldSerifUpper, boldSerifLower, boldSerifDigits)
        val sansClean = mapAlphaDigits(text, sansUpper, sansLower, sansDigits)
        val monoText = mapAlphaDigits(text, monoUpper, monoLower, monoDigits)
        val doubleStruck = mapAlphaDigits(text, doubleStruckUpper, doubleStruckLower, doubleStruckDigits)
        val smallCaps = mapFromChars(text.lowercase(), smallCapsSource, smallCapsTarget)

        return listOf(
            FancyStyleResult("bold_serif", "Serif Bold", FancyCategory.BOLD_SERIF, boldSerif),
            FancyStyleResult("bold_sans", "Sans Bold", FancyCategory.BOLD_SERIF, boldSans),
            FancyStyleResult("italic_serif", "Serif Italic", FancyCategory.BOLD_SERIF, mapAlphaDigits(text, italicSerifUpper, italicSerifLower)),
            FancyStyleResult("bold_italic", "Serif Bold Italic", FancyCategory.BOLD_SERIF, mapAlphaDigits(text, boldItalicUpper, boldItalicLower)),
            FancyStyleResult("sans_clean", "Clean Sans", FancyCategory.MODERN, sansClean),
            FancyStyleResult("italic_sans", "Sans Italic", FancyCategory.MODERN, mapAlphaDigits(text, italicSansUpper, italicSansLower)),
            FancyStyleResult("bold_italic_sans", "Sans Bold Italic", FancyCategory.MODERN, mapAlphaDigits(text, boldItalicSansUpper, boldItalicSansLower)),
            FancyStyleResult("script", "Calligraphy Script", FancyCategory.SCRIPT, mapAlphaDigits(text, scriptUpper, scriptLower)),
            FancyStyleResult("bold_script", "Bold Script", FancyCategory.SCRIPT, mapAlphaDigits(text, boldScriptUpper, boldScriptLower)),
            FancyStyleResult("fraktur", "Gothic Fraktur", FancyCategory.SCRIPT, mapAlphaDigits(text, frakturUpper, frakturLower)),
            FancyStyleResult("bold_fraktur", "Heavy Gothic", FancyCategory.SCRIPT, mapAlphaDigits(text, boldFrakturUpper, boldFrakturLower)),
            FancyStyleResult("double_struck", "Double Struck", FancyCategory.BOLD_SERIF, doubleStruck),
            FancyStyleResult("mono", "Typewriter Mono", FancyCategory.MODERN, monoText),
            FancyStyleResult("small_caps", "Small Caps", FancyCategory.BOLD_SERIF, smallCaps),
            FancyStyleResult("fullwidth", "Vaporwave Wide", FancyCategory.MODERN, mapFromChars(text, fullwidthSource, fullwidthTarget)),
            FancyStyleResult("superscript", "Tiny Superscript", FancyCategory.MODERN, mapFromChars(text, superSource, superTarget)),
            FancyStyleResult("subscript", "Tiny Subscript", FancyCategory.MODERN, mapFromChars(text, subSource, subTarget)),
            FancyStyleResult("circled", "Circled Bubbles", FancyCategory.MODERN, mapAlphaDigits(text, circledUpper, circledLower, circledDigits)),
            FancyStyleResult("neg_circled", "Dark Circles", FancyCategory.MODERN, mapAlphaDigits(text.uppercase(), negCircledUpper, negCircledUpper)),
            FancyStyleResult("squared", "Outlined Squares", FancyCategory.MODERN, mapAlphaDigits(text.uppercase(), squaredUpper, squaredUpper)),
            FancyStyleResult("neg_squared", "Solid Blocks", FancyCategory.MODERN, mapAlphaDigits(text.uppercase(), negSquaredUpper, negSquaredUpper)),
            FancyStyleResult("parenthesized", "Parenthesized", FancyCategory.MODERN, mapAlphaDigits(text, parenUpper, parenLower)),
            FancyStyleResult("upside_down", "Upside Down", FancyCategory.EFFECTS, mapFromChars(text, flipSource, flipTarget).reversed()),
            FancyStyleResult("strikethrough", "Strikethrough", FancyCategory.EFFECTS, combineMark(text, '\u0336')),
            FancyStyleResult("underline", "Underlined", FancyCategory.EFFECTS, combineMark(text, '\u0332')),
            FancyStyleResult("double_underline", "Double Underline", FancyCategory.EFFECTS, combineMark(text, '\u0333')),
            FancyStyleResult("overline", "Overlined", FancyCategory.EFFECTS, combineMark(text, '\u0305')),
            FancyStyleResult("tilde_wave", "Tilde Wave", FancyCategory.EFFECTS, combineMark(text, '\u0334')),
            FancyStyleResult("slash_through", "Slashed", FancyCategory.EFFECTS, combineMark(text, '\u0338')),
            FancyStyleResult("dot_above", "Starry Dots", FancyCategory.EFFECTS, combineMark(text, '\u0307')),
            FancyStyleResult("bracketed", "Cyber Brackets", FancyCategory.SCRIPT, "『 $boldSans 』"),
            FancyStyleResult("lens_brackets", "Studio Lens", FancyCategory.SCRIPT, "【 $sansClean 】"),
            FancyStyleResult("angle_quote", "Editorial Chevron", FancyCategory.SCRIPT, "« $smallCaps »"),
            FancyStyleResult("spark_frame", "Studio Frame", FancyCategory.SCRIPT, "✦ ── $smallCaps ── ✦"),
            FancyStyleResult("crown_frame", "Royal Crest", FancyCategory.SCRIPT, "♛ ◈ $boldSerif ◈ ♛"),
            FancyStyleResult("double_frame", "Header Banner", FancyCategory.SCRIPT, "╔═╡ $boldSerif ╞═╗"),
            FancyStyleResult("corner_box", "Rounded Frame", FancyCategory.SCRIPT, "╭─ $monoText ─╮"),
            FancyStyleResult("winged_banner", "Winged Accent", FancyCategory.SCRIPT, "꧁ $doubleStruck ꧂"),
            FancyStyleResult("dot_spaced", "Spaced Rhythm", FancyCategory.EFFECTS, text.trim().toCharArray().joinToString(" · ")),
            FancyStyleResult("pipe_spaced", "Code Grid Spaced", FancyCategory.EFFECTS, text.trim().toCharArray().joinToString(" | "))
        )
    }

    val symbolGroups = listOf(
        SymbolGroup(
            "sparks",
            "Stars & Astral",
            listOf("✦", "✧", "★", "☆", "✪", "✯", "✰", "❖", "❈", "❋", "✺", "✵", "✴", "✶", "✷", "✸", "✿", "❀", "☾", "☽", "☉", "☄")
        ),
        SymbolGroup(
            "arrows",
            "Arrows & Flow",
            listOf("→", "←", "↑", "↓", "↗", "↘", "↙", "↖", "➜", "➤", "➥", "⟶", "⟵", "⟷", "⇄", "⇅", "↻", "↺", "⟲", "⟳", "«", "»", "‹", "›")
        ),
        SymbolGroup(
            "geometry",
            "Geometric & UI",
            listOf("◆", "◇", "◈", "■", "□", "▪", "▫", "▲", "△", "▼", "▽", "►", "◄", "●", "○", "◎", "◉", "⬢", "⬡", "⌘", "⌖", "❖")
        ),
        SymbolGroup(
            "dividers",
            "Text Dividers & Frames",
            listOf(
                "────────────",
                "════════════",
                "• · ──────── · •",
                "✦ ────────── ✦",
                "◈ ══════════ ◈",
                "╔══════════╗",
                "╚══════════╝",
                "╭──────────╮",
                "╰──────────╯",
                "『 』",
                "【 】",
                "« »",
                "⟨ ⟩",
                "꧁ ꧂"
            )
        ),
        SymbolGroup(
            "checks",
            "Checks & Badges",
            listOf("✓", "✔", "✕", "✖", "✗", "※", "§", "¶", "©", "®", "™", "℠", "℗", "№", "†", "‡", "•", "◦", "‣")
        ),
        SymbolGroup(
            "math_currency",
            "Math & Currency",
            listOf("∞", "≈", "≠", "≤", "≥", "±", "×", "÷", "√", "∑", "∏", "∆", "π", "Ω", "µ", "°", "‰", "$", "€", "£", "¥", "₹", "₿", "¢")
        ),
        SymbolGroup(
            "music_media",
            "Music & Audio",
            listOf("♩", "♪", "♫", "♬", "♭", "♮", "♯", "𝄞", "▸", "◂", "❚❚", "■", "●", "↻", "↺", "⇄", "⟲", "⟳")
        ),
        SymbolGroup(
            "ornaments_cards",
            "Crests & Ornaments",
            listOf("♔", "♕", "♖", "♗", "♘", "♙", "♚", "♛", "♜", "♝", "♞", "♟", "♤", "♡", "♢", "♧", "⚜", "❦", "❧", "☙", "✣", "✤", "✥", "✠")
        ),
        SymbolGroup(
            "tech_keyboard",
            "Tech & Keyboard",
            listOf("⌘", "⌥", "⇧", "⌃", "⏎", "⌫", "⎋", "⇥", "␣", "⏻", "≡", "⋮", "⋯", "⋰", "⋱", "⌈", "⌉", "⌊", "⌋", "⟨", "⟩", "⟪", "⟫")
        ),
        SymbolGroup(
            "editorial_marks",
            "Editorial & Box Blocks",
            listOf("‽", "⸘", "—", "–", "…", "′", "″", "┌─┐", "└─┘", "╔═╗", "╚═╝", "╭─╮", "╰─╯", "╠═╣", "▓▓▓", "▒▒▒", "░░░", "▀▄▀▄")
        )
    )
}
