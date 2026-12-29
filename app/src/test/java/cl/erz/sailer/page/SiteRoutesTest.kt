package cl.erz.sailer.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SiteRoutesTest {
    @Test
    fun `links from other apps`() {
        val site = "https://www.u-cursos.cl"
        assertEquals("$site/ingenieria/2026/2/AB1000/1/foro/?id=1#2", SiteRoutes.fromOutside("http://www.u-cursos.cl/ingenieria/2026/2/AB1000/1/foro/?id=1#2"))
        assertEquals("$site/usuario/0a/horario/", SiteRoutes.fromOutside("HTTPS://WWW.U-Cursos.cl/usuario/0a/horario/"))
        assertEquals("$site/", SiteRoutes.fromOutside(site))
        assertEquals("$site/", SiteRoutes.fromOutside("$site/login?x=1"))
        assertNull(SiteRoutes.fromOutside("https://www.u-cursos.cl.example.com/"))
        assertNull(SiteRoutes.fromOutside("https://www.u-cursos.cl@example.com/"))
        assertNull(SiteRoutes.fromOutside("javascript:alert(1)"))
    }

    @Test
    fun `links shared from other apps`() {
        val site = "https://www.u-cursos.cl"
        assertEquals("$site/x/foro/?id=1", SiteRoutes.fromShared("$site/x/foro/?id=1"))
        assertEquals("$site/x/foro/", SiteRoutes.fromShared("Mira https://example.com y esto (http://u-cursos.cl/x/foro/)."))
        assertNull(SiteRoutes.fromShared("Nada: https://example.com/?u=$site/"))
        assertNull(SiteRoutes.fromShared("hola"))
    }
}
