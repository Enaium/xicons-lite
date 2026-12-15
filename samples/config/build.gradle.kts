val demos = mapOf(
    "Compose" to "compose",
    "Swing" to "swing",
    "Jfx" to "jfx",
    "Imgui" to "imgui",
    "Compencil" to "compencil",
)

demos.forEach { (name, module) ->
    tasks.register("run$name") {
        group = "application"
        description = "Runs the configured SVG $name sample."
        dependsOn("${project.path}:$module:jvmRun")
    }
}
