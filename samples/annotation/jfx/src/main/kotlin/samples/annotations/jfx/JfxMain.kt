package samples.annotations.jfx

import javafx.application.Application
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.layout.HBox
import javafx.stage.Stage
import samples.annotations.AppIcons

class JfxApp : Application() {
    override fun start(primaryStage: Stage) {
        val row = HBox(12.0).apply {
            children.addAll(
                Label("Dog", AppIcons.AnimalDog24Filled),
                Label("Add", AppIcons.Add24Regular),
                Label("Alert", AppIcons.Alert24Filled),
                Label("Access", AppIcons.AccessPoint),
                Label("Circle", AppIcons.CircleOff),
                Label("Settings", AppIcons.Settings),
                Label("Check", AppIcons.CheckCircleFilled),
                Label("Twotone", AppIcons.AlertTwotone),
            )
            style = "-fx-alignment: center-left; -fx-padding: 12;"
        }
        primaryStage.title = "XIcons Lite - Annotations - JavaFX"
        primaryStage.scene = Scene(row, 720.0, 80.0)
        primaryStage.show()
    }
}

fun main(args: Array<String>) = Application.launch(JfxApp::class.java, *args)
