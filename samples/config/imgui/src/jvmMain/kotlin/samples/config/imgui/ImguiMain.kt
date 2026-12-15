package samples.config.imgui

import cn.enaium.imgui.ImFontConfig
import cn.enaium.imgui.ImGui
import cn.enaium.imgui.ImGuiBackendFlags
import cn.enaium.imgui.backends.sdl.ImGuiSdlBackend
import cn.enaium.imgui.backends.sdl.ImGuiSdlRendererBackend
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLColor
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLWindowEventType
import cn.enaium.sdl.SDLWindowFlags
import cn.enaium.xicons.imgui.Icon

fun main(args: Array<String>) {
    runGallery(
        title = "XIcons Lite - Configured SVG folders - ImGui",
        icons = imguiIcons(),
        frames = parseFrames(args),
    )
}

private fun runGallery(title: String, icons: List<Pair<String, Icon>>, frames: Int) {
    SDL.setMainReady()
    if (!SDL.init(SDLInitFlags.VIDEO or SDLInitFlags.EVENTS)) {
        SDL.setHint("SDL_VIDEO_DRIVER", "dummy")
        check(SDL.init(SDLInitFlags.VIDEO or SDLInitFlags.EVENTS)) { "SDL_Init failed: ${SDL.error()}" }
        println("video init fell back to the dummy driver - running headless")
    }

    SDL.createWindow(
        title = title,
        width = 640,
        height = 260,
        flags = SDLWindowFlags.RESIZABLE or SDLWindowFlags.HIGH_PIXEL_DENSITY,
    ).use { window ->
        SDL.createRenderer(window).use { renderer ->
            val context = ImGui.createContext()
            try {
                val imgui = ImGuiSdlBackend(window)
                val backend = ImGuiSdlRendererBackend(renderer)
                imgui.init()

                val io = ImGui.getIO()
                val fonts = io.fonts
                // imgui-kmp's SDL renderer backend renders ImDrawCmd.VtxOffset
                // but does not advertise the capability; without this flag
                // Dear ImGui falls back to 16-bit indices.
                io.backendFlags = io.backendFlags or ImGuiBackendFlags.RENDERER_HAS_VTX_OFFSET
                val density = maxOf(imgui.framebufferScale.x, imgui.framebufferScale.y, 1f)
                fonts.addFontDefault(ImFontConfig(sizePixels = 13f * density, rasterizerDensity = density))
                check(fonts.build()) { "font atlas build failed" }
                val texData = fonts.getTexDataAsRGBA32()
                val fontTextureId = backend.uploadFontTexture(texData.pixels, texData.width, texData.height)
                fonts.setTexID(fontTextureId)

                var frameCount = 0
                var running = true
                while (running && frameCount < frames) {
                    while (true) {
                        val event = SDL.pollEvent() ?: break
                        when (event) {
                            is SDLEvent.Quit -> running = false
                            is SDLEvent.Window ->
                                if (event.type == SDLWindowEventType.CLOSE_REQUESTED) running = false
                            else -> imgui.processEvent(event)
                        }
                    }

                    imgui.newFrame()
                    drawGallery(title, icons)
                    ImGui.render()
                    renderer.drawColor = SDLColor(18, 18, 24, 255)
                    renderer.clear()
                    backend.renderDrawData(ImGui.getDrawData())
                    renderer.present()
                    frameCount++
                }

                backend.close()
            } finally {
                ImGui.destroyContext(context)
            }
        }
    }
    SDL.quit()
}

private fun parseFrames(args: Array<String>): Int {
    var frames = Int.MAX_VALUE
    var i = 0
    while (i < args.size) {
        if (args[i] == "--frames" && i + 1 < args.size) {
            frames = args[i + 1].toIntOrNull() ?: Int.MAX_VALUE
            i++
        }
        i++
    }
    return frames
}
