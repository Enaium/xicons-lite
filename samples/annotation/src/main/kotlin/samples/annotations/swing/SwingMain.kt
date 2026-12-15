package samples.annotations.swing

import samples.annotations.AppIcons
import java.awt.FlowLayout
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.SwingUtilities

fun main() {
    SwingUtilities.invokeLater {
        val frame = JFrame("XIcons Lite - Annotations - Swing")
        frame.layout = FlowLayout(FlowLayout.LEFT, 12, 12)
        frame.add(JLabel("Dog", AppIcons.AnimalDog24Filled, JLabel.CENTER))
        frame.add(JLabel("Add", AppIcons.Add24Regular, JLabel.CENTER))
        frame.add(JLabel("Alert", AppIcons.Alert24Filled, JLabel.CENTER))
        frame.add(JLabel("Access", AppIcons.AccessPoint, JLabel.CENTER))
        frame.add(JLabel("Circle", AppIcons.CircleOff, JLabel.CENTER))
        frame.add(JLabel("Settings", AppIcons.Settings, JLabel.CENTER))
        frame.add(JLabel("Check", AppIcons.CheckCircleFilled, JLabel.CENTER))
        frame.add(JLabel("Twotone", AppIcons.AlertTwotone, JLabel.CENTER))
        frame.setSize(720, 140)
        frame.defaultCloseOperation = JFrame.EXIT_ON_CLOSE
        frame.isVisible = true
    }
}
