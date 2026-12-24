package cl.erz.sailer.page

import cl.erz.sailer.page.PageParser.absent
import cl.erz.sailer.page.PageParser.richHtml
import cl.erz.sailer.page.PageParser.text
import cl.erz.sailer.page.PageParser.tone
import org.jsoup.nodes.Element

/**
 * A form with a row per person of the course: the attendance to a class, the
 * grades of an evaluation. Its rows are [Block.Entry]s.
 */
data class Roster(
    val form: SiteForm,
    /** How grades are written; null if there are none. */
    val scale: GradeScale?,
    /** What an attendance can be; the first is not knowing. */
    val states: List<State>,
) {
    data class State(val value: String, val label: String, val tone: Tone)
}

/** The site's rule for what's typed as a grade: only its digits count. */
data class GradeScale(val min: Float, val max: Float, val decimals: Int) {

    /** "55" and "5,5" are "5.5"; null if it's off the scale. Empty means no grade. */
    fun normalize(text: String): String? {
        val digits = text.filter { it in '0'..'9' }
        if (digits.isEmpty()) return if (text.isBlank()) "" else null
        val padded = digits.padEnd(decimals + 1, '0')
        val grade = padded.take(1) + "." + padded.substring(1, decimals + 1)
        return grade.takeIf { it.toFloat() in min..max }
    }

    companion object {
        private val DECIMALS = Regex("var decimales = (\\d+);")
        private val RANGE = Regex("(\\d+(?:\\.\\d+)?) <= valor && valor <= (\\d+(?:\\.\\d+)?)")
        private const val ONE_DIGIT = "nota.substring( 0, 1 ) + '.' + nota.substring( 1,"

        /** Null if the page's [script] has another rule than the one in [normalize]. */
        fun of(script: String): GradeScale? {
            if (ONE_DIGIT !in script) return null
            val (min, max) = RANGE.find(script)?.destructured ?: return null
            val decimals = DECIMALS.find(script)?.groupValues?.get(1)?.toInt() ?: 1
            return GradeScale(min.toFloat(), max.toFloat(), decimals).takeIf { decimals in 1..3 }
        }
    }
}

/** Reads the forms of [Roster]s. */
internal class RosterReader(private val form: Element, private val url: String, private val scale: GradeScale?) {

    /** Null [roster] if there's nothing to fill in: grades worked out from others. */
    class Result(val roster: Roster?, val entries: List<Block.Entry>, val isComplete: Boolean)

    private val fields = mutableListOf<SiteForm.Field>()

    fun read(table: Element): Result {
        val heads = table.select("> thead > tr").lastOrNull()?.select("> th").orEmpty()
        for (e in form.select("input[type=hidden][name]")) fields += SiteForm.Hidden(e.attr("name"), e.attr("value"))
        var states = emptyList<Roster.State>()
        val entries = table.select("> tbody > tr").mapNotNull { row ->
            if (row.selectFirst("h1") == null) return@mapNotNull null
            if (states.isEmpty()) states = states(row)
            entry(row, heads)
        }
        // Whatever else the form has would be lost when sending.
        val known = fields.map { it.name }.toSet()
        val isComplete = form.select("input[name], select[name], textarea[name]").none { e ->
            e.attr("name") !in known && e.closest(".filtros") == null && !e.hasClass("copiar") && e.attr("type") != "submit"
        }
        val isEditable = fields.any { it !is SiteForm.Hidden }
        val hasGrades = entries.any { it.grades.isNotEmpty() }
        val siteForm = SiteForm(form.absUrl("action").ifEmpty { url }, form.attr("enctype").contains("multipart"), fields, listOf(SiteForm.Submit("", null, "")))
        return Result(
            if (isEditable) Roster(siteForm, scale.takeIf { hasGrades }, states) else null, entries,
            isComplete = isComplete && !(hasGrades && scale == null),
        )
    }

    private fun states(row: Element) = row.select("input[type=radio]").map {
        val cell = it.closest("td")
        Roster.State(it.attr("value"), text(cell), tone(cell))
    }

    private fun entry(row: Element, heads: List<Element>): Block.Entry {
        val cells = row.select("> td")
        val who = cells.first { it.selectFirst("h1") != null }
        val name = text(who.selectFirst("h1"))
        val link = who.selectFirst("h1 a[href]:not(.badge)")?.takeUnless(PageParser::isScript)

        val radios = row.select("input[type=radio][name]")
        val state = radios.firstOrNull()?.attr("name")?.let { field ->
            SiteForm.Choice(field, name, radios.map { SiteForm.Option(it.attr("value"), text(it.closest("td"))) },
                radios.firstOrNull { it.hasAttr("checked") }?.attr("value"), null, isRequired = false)
        }
        val comment = row.selectFirst("textarea[name]")?.let {
            SiteForm.Text(it.attr("name"), name, it.wholeText(), SiteForm.TextKind.PLAIN, it.attr("placeholder"), 0, isRequired = false)
        }
        val isVisible = row.selectFirst("input[type=checkbox][name]")?.let {
            SiteForm.Check(it.attr("name"), text(it.closest("label")), it.attr("value").ifEmpty { "on" }, it.hasAttr("checked"), hidesTimes = false, isRequired = false)
        }
        val grades = mutableListOf<SiteForm.Text>()
        var total: Cell? = null
        cells.forEachIndexed { i, cell ->
            val label = text(heads.getOrNull(i))
            val input = cell.selectFirst("input[type=text][name]")
            if (input != null) grades += SiteForm.Text(input.attr("name"), label, input.attr("value"), SiteForm.TextKind.NUMBER, "", 0, isRequired = false)
            else if (heads.getOrNull(i)?.hasClass("strong") == true && text(cell).isNotEmpty()) total = Cell(label, text(cell), tone(cell.selectFirst("span")))
        }
        fields += listOfNotNull(state, comment, isVisible) + grades
        return Block.Entry(
            id = row.id().ifEmpty { grades.firstOrNull()?.name ?: name },
            person = Person(name, who.selectFirst("img.foto, img.avatar")?.absUrl("src")?.ifEmpty { null }, link?.absUrl("href")),
            detail = text(who.selectFirst("h2")),
            state = state, comment = comment, isCommentVisible = isVisible, grades = grades, total = total,
            note = who.selectFirst(".obs")?.let(::richHtml).orEmpty().trim(),
            date = text(row.selectFirst(".tiempo_rel")),
            isGone = absent(row),
        )
    }
}

/** What has been changed in a [Roster]. */
class RosterState(val roster: Roster) {

    private val state = FormState(roster.form)
    private val fields = roster.form.fields.filterNot { it is SiteForm.Hidden }

    val changed: List<SiteForm.Field> get() = fields.filter(state::isChanged)
    val isChanged: Boolean get() = fields.any(state::isChanged)

    operator fun get(field: SiteForm.Field): String = state[field]
    operator fun set(field: SiteForm.Field, value: String) { state[field] = value }
    fun isChanged(field: SiteForm.Field) = state.isChanged(field)

    /** How many people something changed for. */
    fun count(entries: List<Block.Entry>): Int = entries.count { entry -> entry.fields.any(state::isChanged) }

    /** A changed [field] as someone reads it, before and now; null for a comment, which has no short form. */
    fun change(field: SiteForm.Field): Pair<String, String>? = when (field) {
        is SiteForm.Choice -> label(field, state.before(field)) to label(field, state[field])
        is SiteForm.Text -> if (field.kind != SiteForm.TextKind.NUMBER) null
            else state.before(field).ifEmpty { "–" } to (roster.scale?.normalize(state[field]) ?: state[field]).ifEmpty { "–" }
        else -> null
    }

    private fun label(field: SiteForm.Choice, value: String) = field.options.firstOrNull { it.value == value }?.label ?: "–"

    /** How many are in each of the roster's states. */
    fun tally(entries: List<Block.Entry>): List<Pair<Roster.State, Int>> {
        val counts = entries.mapNotNull { it.state }.groupingBy { state[it] }.eachCount()
        return roster.states.map { it to (counts[it.value] ?: 0) }
    }

    /** The changed grades that aren't one in this scale. */
    fun invalid(): List<SiteForm.Field> {
        val scale = roster.scale ?: return emptyList()
        return changed.filter { it is SiteForm.Text && it.kind == SiteForm.TextKind.NUMBER && scale.normalize(state[it]) == null }
    }

    /**
     * These changes over the roster as it is on the site now: what others saved
     * meanwhile stays. Null if something changed here is no longer in it.
     */
    fun onto(now: Roster): RosterState? {
        val result = RosterState(now)
        val byName = result.fields.associateBy { it.name }
        for (field in changed) result[byName[field.name] ?: return null] = state[field]
        return result
    }

    /** What the site's own page sends: all of an attendance, only the grades that changed. */
    fun encode(): List<Pair<String, String>> {
        val all = state.encode(roster.form.submits.first())
        if (roster.scale == null) return all
        val sent = (roster.form.fields.filterIsInstance<SiteForm.Hidden>() + changed).map { it.name }.toSet()
        return all.filter { it.first in sent }
    }

    /** Which of these changes [now], the site's answer to them, doesn't have. */
    fun missingIn(now: Roster): List<SiteForm.Field> {
        val saved = RosterState(now)
        val byName = saved.fields.associateBy { it.name }
        fun plain(text: String) = text.replace("\r\n", "\n").trim()
        return changed.filter { field -> byName[field.name]?.let { plain(saved[it]) } != plain(state[field]) }
    }
}
