package io.github.sandip_mods.whatsappglass.core

import android.content.res.Resources
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import android.view.ViewGroup
import android.widget.Checkable
import java.lang.reflect.Method

/**
 * Known WhatsApp IDs and helpers (no obfuscated class names).
 * Hardcoded hex IDs match WhatsApp 2.26.47.82 (`264708200`), with
 * runtime `getIdentifier` fallback in case another release shifts IDs.
 */
internal object Wa {

    const val PACKAGE = "com.whatsapp"
    const val PACKAGE_BUSINESS = "com.whatsapp.w4b"
    val PACKAGES = listOf(PACKAGE, PACKAGE_BUSINESS)

    @Volatile
    var activePackage: String = PACKAGE

    const val ID_BAR = 0x7f0b07e0
    const val ID_BAR_CONTAINER = 0x7f0b07e1
    const val ID_BAR_DIVIDER = 0x7f0b07e2
    const val ID_BAR_BACKGROUND = 0x7f0b2a8a
    const val ID_RAIL_STUB = 0x7f0b2a9a
    const val ID_RAIL_BAR = 0x7f0b2a8b
    const val ID_RAIL_CONTAINER = 0x7f0b2a98
    const val ID_ACTIVE_INDICATOR = 0x7f0b2a8d
    const val ID_ICON_CONTAINER = 0x7f0b2a8e
    const val ID_LABELS_GROUP = 0x7f0b2a90

    private val TAB_NAMES = mapOf(
        0x7f0b001f to "business_tools",
        0x7f0b0020 to "calls",
        0x7f0b0021 to "chats",
        0x7f0b0022 to "contacts",
        0x7f0b0023 to "directory",
        0x7f0b0024 to "communities",
        0x7f0b0025 to "payments",
        0x7f0b0026 to "settings",
        0x7f0b0027 to "updates",
        0x7f0b0028 to "you",
    )

    private val idCache = HashMap<String, Int>()
    private var selectedItemIdMethod: Method? = null
    private var selectedItemIdResolved = false

    fun resolveId(res: Resources, name: String, fallback: Int): Int {
        val pkg = activePackage
        val key = "$pkg:$name"
        idCache[key]?.let { return it }
        val resolved = try {
            res.getIdentifier(name, "id", pkg).let {
                if (it != 0 || pkg == PACKAGE) it else res.getIdentifier(name, "id", PACKAGE)
            }
        } catch (_: Throwable) {
            0
        }
        val id = when {
            resolved != 0 -> resolved
            pkg == PACKAGE -> fallback
            else -> 0
        }
        idCache[key] = id
        return id
    }

    fun findBar(root: View): ViewGroup? {
        val id = resolveId(root.resources, "bottom_nav", ID_BAR)
        val view = root.findViewById<View?>(id) as? ViewGroup ?: return null
        return view.takeIf { it.isShown && it.width > 0 }
    }

    fun findRail(root: View): ViewGroup? {
        val id = resolveId(root.resources, "nav_rail", ID_RAIL_BAR)
        val view = root.findViewById<View?>(id) as? ViewGroup ?: return null
        return view.takeIf { it.isShown && it.height > 0 }
    }

    fun findBarContainer(bar: View): ViewGroup? {
        val wantId = resolveId(bar.resources, "bottom_nav_container", ID_BAR_CONTAINER)
        var cur = bar.parent
        while (cur is ViewGroup) {
            if (cur.id == wantId) return cur
            cur = cur.parent
        }
        return null
    }

    fun findBarDivider(root: View): View? {
        val id = resolveId(root.resources, "bottom_nav_divider", ID_BAR_DIVIDER)
        return root.findViewById(id)
    }

    fun findBarBackground(bar: View): View? {
        val wantId = resolveId(bar.resources, "nav_phoenix_rounded_background_container", ID_BAR_BACKGROUND)
        var cur = bar.parent
        while (cur is ViewGroup) {
            if (cur.id == wantId) return cur
            cur = cur.parent
        }
        return null
    }

    fun findFabs(root: View): List<View> {
        val res = root.resources
        return listOf("fab", "fabText", "extended_mini_fab").mapNotNull { name ->
            val id = resolveId(res, name, 0)
            if (id != 0) root.findViewById(id) else null
        }
    }

    /** Direct container holding the tab views inside [bar]. */
    fun tabContainer(bar: ViewGroup): ViewGroup {
        val visibleDirect = (0 until bar.childCount).count { bar.getChildAt(it).visibility == View.VISIBLE }
        if (visibleDirect >= 2) return bar
        for (i in 0 until bar.childCount) {
            val child = bar.getChildAt(i) as? ViewGroup ?: continue
            val count = (0 until child.childCount).count { child.getChildAt(it).visibility == View.VISIBLE }
            if (count >= 2) return child
        }
        return bar
    }

    fun findTabs(bar: ViewGroup, vertical: Boolean): List<Pair<String, View>> {
        val container = tabContainer(bar)
        val raw = (0 until container.childCount).mapNotNull { container.getChildAt(it) }
            .filter { it.visibility == View.VISIBLE }
        val sorted = if (vertical) raw.sortedBy { it.top } else raw.sortedBy { it.left }
        return sorted.map { tab -> nameOf(tab) to tab }
    }

    fun nameOf(view: View): String {
        val id = view.id
        if (id == View.NO_ID || id ushr 24 == 0) return view.javaClass.simpleName
        return try {
            view.resources.getResourceEntryName(id)
        } catch (_: Throwable) {
            (if (activePackage == PACKAGE) TAB_NAMES[id] else null) ?: "0x${Integer.toHexString(id)}"
        }
    }

    fun isSelected(tab: View): Boolean {
        if (tab.isSelected || tab.isActivated) return true
        if ((tab as? Checkable)?.isChecked == true) return true
        val indicator = activeIndicator(tab)
        return indicator != null && indicator.visibility == View.VISIBLE &&
            indicator.width > 0 && indicator.height > 0 && indicator.alpha > 0.01f
    }

    fun selectedIndex(bar: ViewGroup, tabs: List<View>): Int? {
        val selectedId = selectedItemId(bar)
        if (selectedId != null && selectedId != View.NO_ID) {
            val byId = tabs.indexOfFirst { it.id == selectedId }
            if (byId >= 0) return byId
        }
        return tabs.indexOfFirst(::isSelected).takeIf { it >= 0 }
    }

    fun activeIndicator(tab: View): View? {
        val id = resolveId(tab.resources, "navigation_bar_item_active_indicator_view", ID_ACTIVE_INDICATOR)
        return tab.findViewById(id)
    }

    fun iconContainer(tab: View): View? {
        val id = resolveId(tab.resources, "navigation_bar_item_icon_container", ID_ICON_CONTAINER)
        return tab.findViewById(id)
    }

    fun iconView(tab: View): View? {
        val id = resolveId(tab.resources, "navigation_bar_item_icon_view", 0)
        if (id != 0) tab.findViewById<View?>(id)?.let { return it }
        val container = iconContainer(tab) as? ViewGroup ?: return null
        return (0 until container.childCount).map { container.getChildAt(it) }
            .firstOrNull { it.visibility == View.VISIBLE && it.id != activeIndicator(tab)?.id }
    }

    fun labelsGroup(tab: View): View? {
        val id = resolveId(tab.resources, "navigation_bar_item_labels_group", ID_LABELS_GROUP)
        return tab.findViewById(id)
    }

    /** Bounds of [tab]'s visual content (icon + label) relative to [tab] itself. */
    fun contentBounds(tab: View, out: RectF): Boolean {
        out.setEmpty()
        val rect = Rect()
        var found = false
        val waParts = listOfNotNull(iconView(tab) ?: iconContainer(tab), labelsGroup(tab))
        val targets: List<View> = waParts.ifEmpty {
            val vg = tab as? ViewGroup ?: return false
            (0 until vg.childCount).map { vg.getChildAt(it) }
        }
        for (part in targets) {
            if (part.visibility != View.VISIBLE || part.width <= 0) continue
            rect.set(0, 0, part.width, part.height)
            try {
                (tab as? ViewGroup)?.offsetDescendantRectToMyCoords(part, rect)
                if (!found) {
                    out.set(rect)
                    found = true
                } else {
                    out.union(rect.left.toFloat(), rect.top.toFloat(), rect.right.toFloat(), rect.bottom.toFloat())
                }
            } catch (_: Throwable) {
            }
        }
        return found && out.width() > 0f
    }

    /** [view]'s layout origin in [ancestor] coordinates (ancestor translations included, [view]'s own excluded). */
    fun originIn(ancestor: View, view: View, out: PointF) {
        var x = view.left.toFloat()
        var y = view.top.toFloat()
        var cur = view.parent as? View
        while (cur != null && cur !== ancestor) {
            x += cur.left + cur.translationX
            y += cur.top + cur.translationY
            cur = cur.parent as? View
        }
        out.set(x, y)
    }

    /** [view]'s rectangle mapped into [ancestor] coordinates (includes translation). */
    fun rectIn(ancestor: View, view: View, out: RectF) {
        var x = 0f
        var y = 0f
        var cur: View? = view
        while (cur != null && cur !== ancestor) {
            x += cur.left + cur.translationX
            y += cur.top + cur.translationY
            cur = cur.parent as? View
        }
        out.set(x, y, x + view.width, y + view.height)
    }

    private fun selectedItemId(bar: ViewGroup): Int? {
        if (!selectedItemIdResolved) {
            selectedItemIdResolved = true
            selectedItemIdMethod = findMethod(bar.javaClass, "getSelectedItemId")
        }
        return try {
            selectedItemIdMethod?.invoke(bar) as? Int
        } catch (_: Throwable) {
            null
        }
    }

    private fun findMethod(cls: Class<*>?, name: String): Method? {
        var cur = cls
        while (cur != null && cur != Any::class.java) {
            try {
                return cur.getDeclaredMethod(name).apply { isAccessible = true }
            } catch (_: NoSuchMethodException) {
                cur = cur.superclass
            }
        }
        return null
    }
}
