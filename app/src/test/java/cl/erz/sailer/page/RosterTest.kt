package cl.erz.sailer.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The markup is the site's; the people are made up. */
class RosterTest {

    private val course = "https://www.u-cursos.cl/ingenieria/2026/1/XX1001/1/"

    private fun page(body: String, path: String, module: String) =
        PageParser.parse("""<html><body class="logeado"><div id="body" class="ucursos $module focus">$body</div></body></html>""", course + path)

    private fun student(id: String, name: String, state: Int, comment: String = "", extra: String = "", type: String = "") = """
        <tr class="$type" id="a$id"><td class="no-movil">1</td>
        <td class="nombre"><div class="objetoflex"><div class="cargo cargo-alumno"><img alt="X" class="photo foto chica" src="/f/$id.jpg" /></div>
          <div><h1><a href="historial?username=$id">$name</a> </h1><h2>1-9</h2></div></div></td>
        ${listOf("" to "Sin Información", "ok" to "Asistida", "warn" to "Atraso", "wrong" to "Inasistencia", "info" to "Falta Justificada").mapIndexed { i, (tone, label) ->
            """<td class="tipos $tone"><input type="radio" name="asistencias[$id]" ${if (i == state) "checked=\"checked\"" else ""} value="$i" class="as_$i" /><div class="only-movil noprint">$label</div></td>"""
        }.joinToString("")}
        <td class="comentario"><a href="javascript:comentario('x')"><span class="tooltip">Agregar Comentario</span></a>
          <div style="display: none"><textarea name="comentario[$id][texto]" placeholder="Comentario">$comment</textarea>
          <label><input type="checkbox" name="comentario[$id][estado][1]" value="1" />Visible para el estudiante</label></div>$extra</td>
        <td><span class="tiempo_rel"><span class="only-movil">12 Dic</span></span></td></tr>"""

    private fun attendance(rows: String, csrf: String = "c1") = page(
        """<form method="post"><input type="hidden" name="csrf" value="$csrf" /><input type="hidden" name="accion" value="guardar" />
           <table id="asistencia"><thead class="sticky no-movil"><tr><th>Nº</th><th>Persona</th></tr></thead><tbody>$rows</tbody></table>
           <input type="submit" value="Guardar" /></form>""", "asistencias2/asistencia?id=1", "asistencias2",
    )

    private val SitePage.entries get() = blocks.filterIsInstance<Block.Entry>()

    @Test fun attendanceSendsEveryone() {
        val page = attendance(student("a1", "Soto, Ana", 1) + student("b2", "Paz, Luis", 3, type = "eliminado"))
        assertTrue(page.blocks.first() is Block.Tally)
        val (ana, luis) = page.entries
        assertEquals(Person("Soto, Ana", "https://www.u-cursos.cl/f/a1.jpg", "${course}asistencias2/historial?username=a1"), ana.person)
        assertEquals("1-9", ana.detail)
        assertFalse(ana.isGone)
        assertTrue(luis.isGone)
        assertEquals(listOf(Tone.NONE, Tone.OK, Tone.WARN, Tone.WRONG, Tone.INFO), page.roster!!.states.map { it.tone })

        val state = RosterState(page.roster!!)
        assertFalse(state.isChanged)
        state[luis.state!!] = "4"
        state[luis.comment!!] = "Certificado\nmédico"
        state[luis.isCommentVisible!!] = luis.isCommentVisible!!.value
        assertEquals(1, state.count(page.entries))
        assertEquals(listOf(0, 1, 0, 0, 1), state.tally(page.entries).map { it.second })
        assertEquals(
            listOf("csrf" to "c1", "accion" to "guardar", "asistencias[a1]" to "1", "comentario[a1][texto]" to "",
                "asistencias[b2]" to "4", "comentario[b2][texto]" to "Certificado\r\nmédico", "comentario[b2][estado][1]" to "1"),
            state.encode(),
        )
        assertEquals("Inasistencia" to "Falta Justificada", state.change(luis.state!!))
        assertNull(state.change(luis.comment!!))
        // Back to how it was: nothing to save.
        state[luis.state!!] = "3"
        state[luis.comment!!] = ""
        state[luis.isCommentVisible!!] = ""
        assertFalse(state.isChanged)
    }

    @Test fun savingKeepsWhatOthersSavedMeanwhile() {
        val page = attendance(student("a1", "Soto, Ana", 0) + student("b2", "Paz, Luis", 0))
        val state = RosterState(page.roster!!)
        state[page.entries[0].state!!] = "1"
        // By now someone else marked Luis.
        val merged = state.onto(attendance(student("a1", "Soto, Ana", 0) + student("b2", "Paz, Luis", 2), csrf = "c2").roster!!)!!
        assertEquals(listOf("c2", "1", "2"), merged.encode().filter { it.first == "csrf" || it.first.startsWith("asistencias") }.map { it.second })
        assertTrue(state.missingIn(attendance(student("a1", "Soto, Ana", 1)).roster!!).isEmpty())
        assertEquals(1, state.missingIn(attendance(student("a1", "Soto, Ana", 0)).roster!!).size)
        // Ana is no longer there to be marked.
        assertNull(state.onto(attendance(student("b2", "Paz, Luis", 2)).roster!!))
    }

    @Test fun rosterWithAnUnknownInputIsLeftToTheSite() {
        val page = attendance(student("a1", "Soto, Ana", 1, extra = """<input type="text" name="minutos[a1]" />"""))
        assertNull(page.roster)
        assertFalse((page.blocks.single() as Block.Form).form.isComplete)
    }

    private fun script(range: String = "1 <= valor && valor <= 7", decimals: String = "var decimales = 1;") =
        "<script>$decimals nota  = nota.substring( 0, 1 ) + '.' + nota.substring( 1, decimales + 1 ); nota  = $range ? nota : '';</script>"

    private fun grades(rows: String, heads: String, script: String = script(), foot: String = "") = page(
        """$script<ul class="upload"><li><a class="toggleable importar" href="#importar">Subir</a></li></ul>
           <form id="importar" class="importar toggleable" method="post"><input type="file" name="f" /></form>
           <form method="post" id="formulario"><input type="hidden" name="csrf" value="c1" /><div class="filtros"><input type="checkbox" name="obs" value="1" /></div>
           <table id="notas"><thead><tr><th>Nº</th><th><h1>Persona</h1></th>$heads</tr></thead><tbody>$rows</tbody><tfoot>$foot</tfoot></table></form>""",
        "notas/notas?id_evaluacion=1", "notas",
    )

    private fun who(name: String, note: String = "") = """<td>1</td><td><div class="objetoflex"><img alt="X" class="foto" src="/f.jpg" /><div>
        <h1><a href="historial?rut=1">$name</a> <a class="badge observacion" href="javascript:x()"></a></h1><h2><span class="noprint">1-9</span><span class="only-print">1-9</span></h2></div></div>
        ${if (note.isEmpty()) "" else """<div class="noprint obs" style="display: none"><span class="ta">$note</span></div>"""}</td>"""

    private fun grade(rut: Int, question: Int, value: String) = """<td><input type="text" name="notas[$rut][$question]" value="$value" /></td>"""

    @Test fun onlyChangedGradesAreSent() {
        val page = grades(
            "<tr>${who("Soto, Ana", "Muy bien")}${grade(1, 1, "2.0")}${grade(1, 2, "1.0")}<td><span class=\"wrong\">3.0</span></td></tr>" +
                "<tr>${who("Paz, Luis")}${grade(2, 1, "")}${grade(2, 2, "")}<td></td></tr>",
            "<th>P1</th><th>P2</th><th class=\"strong\">Prom.</th>",
            foot = "<tr><td></td><td>Promedio</td><td>2.0</td><td>1.0</td><td>3.0</td></tr>",
        )
        val (ana, luis) = page.entries
        assertEquals(listOf("P1", "P2"), ana.grades.map { it.label })
        assertEquals(Cell("Prom.", "3.0", Tone.WRONG), ana.total)
        assertEquals("1-9", ana.detail)
        assertTrue("Muy bien" in ana.note)
        assertNull(luis.total)
        assertEquals(Block.Item(title = "Promedio", value = Cell("Prom.", "3.0"), cells = listOf(Cell("P1", "2.0"), Cell("P2", "1.0"))), page.blocks.last())

        val state = RosterState(page.roster!!)
        state[ana.grades[1]] = "4.0"
        state[luis.grades[0]] = "9"
        assertEquals(listOf(luis.grades[0]), state.invalid())
        state[luis.grades[0]] = ""
        assertTrue(state.invalid().isEmpty())
        assertEquals(listOf("csrf" to "c1", "notas[1][2]" to "4.0"), state.encode())
        assertEquals("1.0" to "4.0", state.change(ana.grades[1]))
    }

    @Test fun gradesAreWrittenAsTheSiteDoes() {
        val scale = GradeScale.of(script())!!
        assertEquals(listOf("5.5", "5.5", "5.0", "6.4", "1.0", "", null, null, null), listOf("55", "5,5", "5", "6.45", "10", " ", "0.9", "8", ".").map(scale::normalize))
        assertEquals("5.55", GradeScale(1f, 7f, 2).normalize("555"))
        // Another rule: not to be guessed.
        assertNull(GradeScale.of("nota = parseInt( nota );"))
        assertNull(grades("<tr>${who("Soto, Ana")}${grade(1, 1, "2.0")}</tr>", "<th>Nota</th>", script = "").roster)
    }

    @Test fun calculatedGradesAreOnlyShown() {
        val page = grades("<tr>${who("Soto, Ana", "prom(1,5)")}<td><span>3.4</span></td></tr>", "<th class=\"strong\">Prom.</th>", script = "")
        assertNull(page.roster)
        assertEquals("3.4", page.entries.single().total?.text)
    }

    @Test fun evaluationsAreUnderTheirCategory() {
        fun row(category: String, title: String, status: String) = """<tr><td>1</td><td>$category</td><td><h1><a href="notas?id_evaluacion=1">$title</a></h1></td>
            <td><a href="javascript:sendStatus('publicar?id_evaluacion=1')" class="status_$status"><span>x</span></a></td></tr>"""
        val page = page(
            """<a href="#importar" class="toggleable importar">Importar</a><form id="importar" class="importar toggleable" method="post"><input type="file" name="archivo" /></form>
               <a href="papelera" class="papelera">Papelera (3)</a>
               <table><thead><tr><th>Nº</th><th class="group">Categoría</th><th>Evaluación</th><th>Publicada</th></tr></thead>
               <tbody>${row("Controles", "Control 1", "on")}${row("Controles", "Control 2", "off")}${row("Tareas", "Tarea 1", "on")}</tbody></table>""", "notas/", "notas",
        )
        assertEquals(listOf("Controles", "Tareas"), page.blocks.filterIsInstance<Block.Heading>().map { it.text })
        val items = page.blocks.filterIsInstance<Block.Item>()
        assertEquals(listOf(emptyList(), listOf(Pill("No publicada", Tone.WARN)), emptyList()), items.map { it.pills })
        assertTrue(items.all { it.cells.isEmpty() })
        assertEquals(listOf("Papelera (3)"), page.actions.map { it.label })
    }

    private fun act(box: String) = page(
        """<div class="caja"><h2>Consideraciones</h2><ol><li>Una sola vez</li></ol></div><form class="filtros"><label><input type="checkbox" name="mostrar" />Mostrar</label></form>
           <form method="post" id="formulario"><input type="hidden" name="accion" value="enviar" /><table id="acta"><thead><tr><th>Nº</th><th class="responsive-main">Persona</th><th></th><th>Nota</th><th>Fecha</th></tr></thead>
           <tbody><tr><td>1</td><td><img alt="X" class="foto" src="/f.jpg" /><h1>Soto, Ana</h1><div class="formula dialog"><span>4.7</span></div></td><td>$box</td><td><h1 class="strong">4.7</h1></td>
           <td class="ok"><h1>22/12</h1><h2>Por <a class="usuario" href="/usuario/a/">Eva</a></h2></td></tr></tbody></table></form>""", "actas/", "actas",
    )

    @Test fun sentFinalGradesAreShownAndTheRestLeftToTheSite() {
        val (rules, ana) = act("").blocks
        assertEquals(listOf(Block.Text("• Una sola vez")), (rules as Block.Fold).rows)
        ana as Block.Item
        assertEquals("Soto, Ana", ana.person?.name)
        assertEquals("4.7", ana.value?.text)
        assertEquals(listOf(Cell("Fecha", "22/12 · Por Eva", Tone.OK)), ana.cells)
        assertTrue(act("""<input type="checkbox" name="enviar[1]" />""").blocks.any { it is Block.Form })
    }

    @Test fun submissions() {
        val page = page(
            """<form method="post" id="form"><input type="hidden" name="accion" value="bajar" /><table id="lista_entregas"><thead><tr><th><input type="checkbox" name="td" /></th><th>Persona</th><th>Entrega</th><th>Tiempo Dedicado</th></tr></thead>
               <tbody><tr><td><input type="checkbox" name="seleccion[]" value="7" /></td><td><img alt="X" class="foto" src="/f.jpg" /><h1><a href="feedback?id=1&id_entrega=7">Soto, Ana</a></h1><h2>1-9</h2></td>
               <td><h1><a class="file txt" href="corregir?_bajar=1&bajar=7">Entrega del 14/11</a> <em>2 kb</em> <div class="pill wrong">Atraso</div></h1></td><td class="ok"><h1>50m</h1></td></tr>
               <tr><td></td><td><h1>Paz, Luis</h1><h2>1-9</h2></td><td></td><td></td></tr></tbody></table></form>""", "tareas/corregir?id=1", "tareas",
        )
        val all = page.actions.single()
        assertTrue(all.isDownload)
        assertEquals(listOf("accion" to "bajar", "seleccion[]" to "7"), all.post)
        val (ana, luis) = page.blocks.map { it as Block.Item }
        assertEquals("${course}tareas/corregir?_bajar=1&bajar=7", ana.download)
        assertEquals("${course}tareas/feedback?id=1&id_entrega=7", ana.url)
        assertEquals("Entrega del 14/11", ana.date)
        assertEquals(listOf(Pill("Atraso", Tone.WRONG)), ana.pills)
        assertEquals(listOf(Cell("Tiempo Dedicado", "50m", Tone.OK)), ana.cells)
        assertNull(luis.download)
    }

    @Test fun whatAClassIsLike() {
        val dot = """<span title="Mujer" class="viz-dots-element"><strong>1</strong></span>"""
        val bars = page("""<div class="stats"><h1>Sexo</h1><div class="viz viz-dots">$dot$dot<span title="Hombre" class="viz-dots-element"></span></div></div>""", "integrantes/stats", "integrantes").blocks
        assertEquals(listOf(Block.Heading("Sexo"), Block.Bar("Mujer", "2", 100f, Tone.NONE), Block.Bar("Hombre", "1", 50f, Tone.NONE)), bars)
    }

    @Test fun teachersRoutes() {
        assertTrue(SiteRoutes.isNative("${course}servicios/"))
        assertTrue(SiteRoutes.isNative("${course}servicios/visibilidades"))
        assertFalse(SiteRoutes.isNative("${course}servicios/importar"))
        assertTrue(SiteRoutes.isNative("${course}integrantes/stats"))
        assertFalse(SiteRoutes.isNative("${course}integrantes/agregar"))
    }
}
