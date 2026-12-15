package samples.config.swing

import samples.config.icons.swing.antd.AlertTwotone
import samples.config.icons.swing.antd.CheckCircleFilled
import samples.config.icons.swing.fluent.Add24Regular
import samples.config.icons.swing.fluent.Alert24Filled
import samples.config.icons.swing.fluent.AnimalDog24Filled
import java.awt.FlowLayout
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.SwingUtilities

fun main() {
    SwingUtilities.invokeLater {
        val frame = JFrame("XIcons Lite - Configured SVG folders - Swing")
        frame.layout = FlowLayout(FlowLayout.LEFT, 12, 12)
        frame.add(JLabel("Dog", AnimalDog24Filled(), JLabel.CENTER))
        frame.add(JLabel("Alert", Alert24Filled(), JLabel.CENTER))
        frame.add(JLabel("Add", Add24Regular(), JLabel.CENTER))
        frame.add(JLabel("Check", CheckCircleFilled(), JLabel.CENTER))
        frame.add(JLabel("Twotone", AlertTwotone(), JLabel.CENTER))
        frame.setSize(560, 140)
        frame.defaultCloseOperation = JFrame.EXIT_ON_CLOSE
        frame.isVisible = true
    }
}
