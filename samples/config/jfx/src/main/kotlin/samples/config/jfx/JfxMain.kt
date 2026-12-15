package samples.config.jfx

import javafx.application.Application
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.layout.HBox
import javafx.stage.Stage
import samples.config.icons.jfx.antd.AlertTwotone
import samples.config.icons.jfx.antd.CheckCircleFilled
import samples.config.icons.jfx.fluent.Add24Regular
import samples.config.icons.jfx.fluent.Alert24Filled
import samples.config.icons.jfx.fluent.AnimalDog24Filled

class JfxApp : Application() {
    override fun start(primaryStage: Stage) {
        val row = HBox(12.0).apply {
            children.addAll(
                Label("Dog", AnimalDog24Filled()),
                Label("Alert", Alert24Filled()),
                Label("Add", Add24Regular()),
                Label("Check", CheckCircleFilled()),
                Label("Twotone", AlertTwotone()),
            )
            style = "-fx-alignment: center-left; -fx-padding: 12;"
        }
        primaryStage.title = "XIcons Lite - Configured SVG folders - JavaFX"
        primaryStage.scene = Scene(row, 560.0, 80.0)
        primaryStage.show()
    }
}

fun main(args: Array<String>) = Application.launch(JfxApp::class.java, *args)
