package cl.erz.sailer.ui.calendar

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import androidx.core.view.doOnLayout
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * The periods of a calendar side by side, to swipe through them: grids of
 * hours, months or lists, whichever [kind] says. [bind] fills a page, given
 * its number.
 */
class CalendarPagerAdapter(
    private val kind: () -> Kind,
    private val newList: () -> CalendarListAdapter,
    private val bind: (Page, Int) -> Unit,
) : RecyclerView.Adapter<CalendarPagerAdapter.Page>() {

    enum class Kind { GRID, MONTH, LIST }

    sealed class Page(view: View) : RecyclerView.ViewHolder(view)
    class Grid(val scroll: NestedScrollView, val grid: TimeGridView) : Page(scroll)
    class Month(val grid: MonthGridView) : Page(grid)
    class Rows(val list: RecyclerView, val rows: CalendarListAdapter) : Page(list)

    private val bound = mutableSetOf<Page>()

    // The hours stay in place from one page to the next.
    private var scrollY = 0
    private var isFollowing = false

    /** Fills the pages on screen, and those kept next to it, again. */
    fun refresh() {
        for (page in bound) page.bindingAdapterPosition.takeIf { it != RecyclerView.NO_POSITION }?.let { bind(page, it) }
    }

    /** For when [kind] changes. */
    @SuppressLint("NotifyDataSetChanged") // Every page is another view.
    fun reset() = notifyDataSetChanged()

    override fun getItemCount() = 2 * MIDDLE + 1

    override fun getItemViewType(position: Int) = kind().ordinal

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Page {
        val context = parent.context
        val page = when (Kind.entries[viewType]) {
            Kind.GRID -> {
                val grid = TimeGridView(context)
                val scroll = NestedScrollView(context).apply {
                    isFillViewport = true
                    addView(grid, MATCH_PARENT, WRAP_CONTENT)
                    addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> grid.viewportHeight = v.height }
                }
                Grid(scroll, grid).also { page ->
                    scroll.setOnScrollChangeListener(NestedScrollView.OnScrollChangeListener { _, _, y, _, _ -> scrolled(page, y) })
                }
            }
            Kind.MONTH -> Month(MonthGridView(context))
            Kind.LIST -> {
                val rows = newList()
                val list = RecyclerView(context).apply {
                    layoutManager = LinearLayoutManager(context)
                    adapter = rows
                    clipToPadding = false
                    setPadding(0, 0, 0, (16 * resources.displayMetrics.density).toInt())
                }
                Rows(list, rows)
            }
        }
        page.itemView.layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        return page
    }

    private fun scrolled(page: Grid, y: Int) {
        if (isFollowing || page !in bound) return
        scrollY = y
        follow { for (other in bound) if (other is Grid && other !== page) other.scroll.scrollTo(0, y) }
    }

    private fun follow(scroll: () -> Unit) {
        isFollowing = true
        scroll()
        isFollowing = false
    }

    override fun onBindViewHolder(holder: Page, position: Int) {
        bound += holder
        bind(holder, position)
        when (holder) {
            is Grid -> holder.scroll.doOnLayout { follow { holder.scroll.scrollTo(0, scrollY) } }
            is Rows -> holder.list.scrollToPosition(0)
            is Month -> {}
        }
    }

    override fun onViewRecycled(holder: Page) {
        bound -= holder
    }

    companion object {
        /** The page to start on, with room to swipe both ways. */
        const val MIDDLE = 5000
    }
}
