package samples.annotations.imgui

import cn.enaium.imgui.ImGui
import cn.enaium.imgui.ImGuiCond
import cn.enaium.imgui.ImGuiWindowFlags
import cn.enaium.imgui.ImVec2
import cn.enaium.xicons.imgui.Icon
import samples.annotations.AppIcons

fun imguiIcons(): List<Pair<String, Icon>> = listOf(
    "AnimalDog24Filled" to AppIcons.AnimalDog24Filled,
    "Add24Regular" to AppIcons.Add24Regular,
    "Alert24Filled" to AppIcons.Alert24Filled,
    "AccessPoint" to AppIcons.AccessPoint,
    "CircleOff" to AppIcons.CircleOff,
    "Settings" to AppIcons.Settings,
    "CheckCircleFilled" to AppIcons.CheckCircleFilled,
    "AlertTwotone" to AppIcons.AlertTwotone,
)

fun drawGallery(title: String, icons: List<Pair<String, Icon>>) {
    ImGui.setNextWindowPos(ImVec2(0f, 0f), ImGuiCond.ALWAYS)
    ImGui.setNextWindowSize(ImGui.getIO().displaySize, ImGuiCond.ALWAYS)
    ImGui.begin(
        "Preview",
        null,
        ImGuiWindowFlags.NO_TITLE_BAR or ImGuiWindowFlags.NO_RESIZE or ImGuiWindowFlags.NO_MOVE,
    )
    ImGui.textUnformatted(title)
    ImGui.separator()

    val iconSize = 32f
    val cellWidth = maxOf(
        92f,
        icons.maxOfOrNull { (name, _) -> ImGui.calcTextSize(name).x }?.plus(16f) ?: 92f,
    )
    val cellHeight = 76f
    val startPos = ImGui.getCursorScreenPos()
    val avail = ImGui.getContentRegionAvail()
    val columns = maxOf(1, (avail.x / cellWidth).toInt())
    icons.forEachIndexed { index, (name, icon) ->
        val col = index % columns
        val row = index / columns
        val x = startPos.x + col * cellWidth
        val y = startPos.y + row * cellHeight

        ImGui.setCursorScreenPos(ImVec2(x, y))
        icon.draw(size = iconSize, color = 0xFFE0E0E0.toInt())
        ImGui.setCursorScreenPos(ImVec2(x, y + iconSize + 6f))
        ImGui.textUnformatted(name)
    }
    val rows = (icons.size + columns - 1) / columns
    ImGui.dummy(ImVec2(avail.x, rows * cellHeight))
    ImGui.end()
}
