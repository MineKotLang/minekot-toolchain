package org.minekot.toolchain

import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.*
import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser
import org.minekot.toolchain.i18n.ToolchainCodestyleMessages
import java.io.File

/** Validates deterministic MineKot Markdown requirements. */
internal object MineKotMarkdownVerifier {
    /** Returns path-prefixed Markdown violations. */
    fun violations(
        file: File,
        root: File,
    ): List<String> {
        val relativePath = file.relativeTo(root).invariantSeparatorsPath
        val source = file.readText()
        val lines = source.lines().dropLastWhile(String::isEmpty)
        val excludedLines = formatterExcludedLines(lines)
        val document = markdownParser.parse(source)
        return buildList {
            addAll(lineViolations(relativePath, lines, excludedLines))
            addAll(documentViolations(relativePath, file, document, lines, excludedLines))
        }
    }

    private fun lineViolations(
        path: String,
        lines: List<String>,
        excludedLines: Set<Int>,
    ): List<String> = buildList {
        var openFence: String? = null
        lines.forEachIndexed { index, line ->
            val lineNumber = index + 1
            if (lineNumber in excludedLines) {
                return@forEachIndexed
            }
            val fenceMatch = fencePattern.matchEntire(line)
            if (fenceMatch != null) {
                val marker = fenceMatch.groupValues[1]
                if (openFence == null) {
                    openFence = marker
                    if (fenceLanguagePattern.matchEntire(line)?.groupValues?.get(1).isNullOrBlank()) {
                        add(ToolchainCodestyleMessages.markdown_fence_languageRequired(path, lineNumber))
                    }
                    return@forEachIndexed
                } else if (marker[0] == openFence[0] && marker.length >= openFence.length &&
                    line.trim().all { character -> character == marker[0] }
                ) {
                    openFence = null
                    return@forEachIndexed
                }
            }
            val fenced = openFence != null
            if (line.length > MARKDOWN_COLUMN_LIMIT) {
                add(ToolchainCodestyleMessages.markdown_line_tooLong(path, lineNumber, MARKDOWN_COLUMN_LIMIT))
            }
            if ('\t' in line) {
                add(ToolchainCodestyleMessages.markdown_tabs_forbidden(path, lineNumber))
            }
            if (!fenced) {
                if (unorderedListPattern.containsMatchIn(line)) {
                    add(ToolchainCodestyleMessages.markdown_list_unorderedHyphens(path, lineNumber))
                }
                if (orderedParenthesisPattern.containsMatchIn(line)) {
                    add(ToolchainCodestyleMessages.markdown_list_orderedPeriod(path, lineNumber))
                }
                if (setextHeadingPattern.matches(line) && index > 0 && lines[index - 1].isNotBlank()) {
                    add(ToolchainCodestyleMessages.markdown_heading_atx(path, lineNumber))
                }
                if (underscoreEmphasisPattern.containsMatchIn(line)) {
                    add(ToolchainCodestyleMessages.markdown_emphasis_asterisks(path, lineNumber))
                }
                if (indentedCodePattern.containsMatchIn(line)) {
                    add(ToolchainCodestyleMessages.markdown_code_fenced(path, lineNumber))
                }
                if (tableSeparatorPattern.matches(line)) {
                    val cells = line.trim().removeSurrounding("|").split('|').map(String::trim)
                    if (cells.any { cell -> !cell.startsWith(':') && !cell.endsWith(':') }) {
                        add(ToolchainCodestyleMessages.markdown_table_alignment(path, lineNumber))
                    }
                }
            }
        }
    }

    private fun documentViolations(
        path: String,
        file: File,
        document: Node,
        lines: List<String>,
        excludedLines: Set<Int>,
    ): List<String> = buildList {
        var previousHeadingLevel = 0
        val headingAnchors by lazy { document.headingAnchors() }
        document.accept(
            object : AbstractVisitor() {
                override fun visit(heading: Heading) {
                    val line = heading.lineNumber() ?: return
                    if (line in excludedLines) {
                        return
                    }
                    if (previousHeadingLevel > 0 && heading.level > previousHeadingLevel + 1) {
                        add(ToolchainCodestyleMessages.markdown_heading_hierarchy(path, line))
                    }
                    previousHeadingLevel = heading.level
                    if (line > 1 && lines.getOrNull(line - 2)?.isNotBlank() == true) {
                        add(ToolchainCodestyleMessages.markdown_heading_blankBefore(path, line))
                    }
                    if (lines.getOrNull(line)?.isNotBlank() == true) {
                        add(ToolchainCodestyleMessages.markdown_heading_blankAfter(path, line))
                    }
                    val title = heading.plainText()
                    if (title.isNotBlank() && title == title.uppercase() && title.any(Char::isLetter)) {
                        add(ToolchainCodestyleMessages.markdown_heading_sentenceCase(path, line))
                    }
                    visitChildren(heading)
                }

                override fun visit(paragraph: Paragraph) {
                    val spans = paragraph.sourceSpans
                    val first = spans.minOfOrNull { span -> span.lineIndex }
                    val last = spans.maxOfOrNull { span -> span.lineIndex }
                    if (first != null && last != null && first != last && (first + 1..last + 1).none(excludedLines::contains)) {
                        add(ToolchainCodestyleMessages.markdown_paragraph_hardWrap(path, first + 1))
                    }
                    visitChildren(paragraph)
                }

                override fun visit(link: Link) {
                    val line = link.lineNumber() ?: return
                    if (line !in excludedLines) {
                        val label = link.plainText().trim().lowercase()
                        if (label in nonDescriptiveLinkLabels) {
                            add(ToolchainCodestyleMessages.markdown_link_descriptiveText(path, line))
                        }
                        if (link.destination.startsWith('#')) {
                            if (link.destination.removePrefix("#") !in headingAnchors) {
                                add(
                                    ToolchainCodestyleMessages.markdown_link_missingAnchor(
                                        path,
                                        line,
                                        link.destination,
                                    ),
                                )
                            }
                        } else if (link.destination.isLocalPath()) {
                            val target = file.parentFile.resolve(link.destination.substringBefore('#')).normalize()
                            if (!target.exists()) {
                                add(
                                    ToolchainCodestyleMessages.markdown_link_missingTarget(
                                        path,
                                        line,
                                        link.destination,
                                    ),
                                )
                            }
                        }
                    }
                    visitChildren(link)
                }

                override fun visit(image: Image) {
                    val line = image.lineNumber() ?: return
                    if (line !in excludedLines) {
                        val alt = image.plainText().trim()
                        if (alt.length < MINIMUM_DESCRIPTIVE_TEXT_LENGTH || alt.equals(
                                File(image.destination).name,
                                true,
                            )
                        ) {
                            add(ToolchainCodestyleMessages.markdown_image_descriptiveAlt(path, line))
                        }
                        if (image.destination.startsWith('/')) {
                            add(ToolchainCodestyleMessages.markdown_image_relativePath(path, line))
                        }
                    }
                    visitChildren(image)
                }

                override fun visit(blockQuote: BlockQuote) {
                    addSpacingViolation(
                        path,
                        blockQuote,
                        lines,
                        excludedLines,
                        ToolchainCodestyleMessages.markdown_subject_blockquotes(),
                        this@buildList,
                    )
                    visitChildren(blockQuote)
                }

                override fun visit(thematicBreak: ThematicBreak) {
                    val line = thematicBreak.lineNumber() ?: return
                    if (line !in excludedLines && lines.getOrNull(line - 1)?.trim()
                            ?.any { character -> character != '-' } == true
                    ) {
                        add(ToolchainCodestyleMessages.markdown_rule_hyphens(path, line))
                    }
                    addSpacingViolation(
                        path,
                        thematicBreak,
                        lines,
                        excludedLines,
                        ToolchainCodestyleMessages.markdown_subject_horizontalRules(),
                        this@buildList,
                    )
                    visitChildren(thematicBreak)
                }
            },
        )
    }

    private fun addSpacingViolation(
        path: String,
        node: Node,
        lines: List<String>,
        excludedLines: Set<Int>,
        subject: String,
        violations: MutableList<String>,
    ) {
        val first = node.sourceSpans.minOfOrNull { span -> span.lineIndex } ?: return
        val last = node.sourceSpans.maxOfOrNull { span -> span.lineIndex } ?: return
        val line = first + 1
        if (line in excludedLines) {
            return
        }
        if (first > 0 && lines.getOrNull(first - 1)?.isNotBlank() == true || lines.getOrNull(last + 1)
                ?.isNotBlank() == true
        ) {
            violations.add(ToolchainCodestyleMessages.markdown_spacing_blankLines(path, line, subject))
        }
    }

    private fun formatterExcludedLines(lines: List<String>): Set<Int> = buildSet {
        var excluded = false
        lines.forEachIndexed { index, line ->
            if (FORMATTER_OFF in line) {
                excluded = true
            }
            if (excluded) {
                add(index + 1)
            }
            if (FORMATTER_ON in line) {
                excluded = false
            }
        }
    }

    private fun Node.headingAnchors(): Set<String> = buildSet {
        accept(
            object : AbstractVisitor() {
                override fun visit(heading: Heading) {
                    add(
                        heading.plainText().lowercase()
                            .replace(nonAnchorCharacters, "")
                            .trim()
                            .replace(whitespacePattern, "-"),
                    )
                    visitChildren(heading)
                }
            },
        )
    }

    private fun Node.plainText(): String = buildString {
        this@plainText.accept(
            object : AbstractVisitor() {
                override fun visit(text: Text) {
                    append(text.literal)
                }

                override fun visit(code: Code) {
                    append(code.literal)
                }
            },
        )
    }

    private fun Node.lineNumber(): Int? = sourceSpans.minOfOrNull { span -> span.lineIndex + 1 }

    private fun String.isLocalPath(): Boolean =
        isNotBlank() && !startsWith('#') && !contains("://") && !startsWith("mailto:")

    private const val MARKDOWN_COLUMN_LIMIT: Int = 999
    private const val MINIMUM_DESCRIPTIVE_TEXT_LENGTH: Int = 5
    private const val FORMATTER_OFF: String = "@formatter:off"
    private const val FORMATTER_ON: String = "@formatter:on"
    private val markdownParser: Parser = Parser.builder()
        .extensions(listOf(TablesExtension.create()))
        .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES)
        .build()
    private val fencePattern: Regex = Regex("^\\s*(`{3,}|~{3,}).*")
    private val fenceLanguagePattern: Regex = Regex("^\\s*(?:`{3,}|~{3,})([A-Za-z0-9_+-]*)\\s*")
    private val unorderedListPattern: Regex = Regex("^\\s*[*+]\\s+")
    private val orderedParenthesisPattern: Regex = Regex("^\\s*\\d+\\)\\s+")
    private val setextHeadingPattern: Regex = Regex("^\\s*(?:=+|-+)\\s*")
    private val underscoreEmphasisPattern: Regex = Regex("(?<![A-Za-z0-9])_{1,2}[^_\\n]+_{1,2}(?![A-Za-z0-9])")
    private val indentedCodePattern: Regex = Regex("^(?: {4}|\\t)\\S")
    private val tableSeparatorPattern: Regex = Regex("^\\s*\\|?\\s*:?-{3,}:?(?:\\s*\\|\\s*:?-{3,}:?)+\\s*\\|?\\s*")
    private val nonAnchorCharacters: Regex = Regex("[^a-z0-9 _-]")
    private val whitespacePattern: Regex = Regex("\\s+")
    private val nonDescriptiveLinkLabels: Set<String> = setOf("click here", "here", "link", "more")
}
