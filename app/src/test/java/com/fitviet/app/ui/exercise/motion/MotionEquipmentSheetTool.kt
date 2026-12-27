package com.fitviet.app.ui.exercise.motion

import java.awt.Color
import java.awt.Font
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Not a check: one cell per phase-2 equipment kind next to a standing figure, to review the
 * equipment art. `MOTION_EQUIPMENT_SHEET=docs/ui/r2-motion-phase2/equipment.png ./gradlew.bat testDebugUnitTest --tests '*MotionEquipmentSheetTool*'`
 */
class MotionEquipmentSheetTool {
    @Test
    fun render() {
        val path = System.getenv("MOTION_EQUIPMENT_SHEET")
        assumeTrue(!path.isNullOrBlank())
        val pal = MotionPalette.of(false, 0xFF161B0E.toInt(), 0xFFB7F542.toInt(), MotionStyle.SOLID)
        val stand = Pose(pelvis = Vec3(0f, Body.HIP_HEIGHT - 2f, 0f), legR = LimbPose.foot(0f, 12f), legL = LimbPose.foot(0f, 12f))
        val reach = stand.arms(LimbPose.armFk(flex = 70f, abd = 10f, bend = 20f))
        val sit = Pose(pelvis = Vec3(0f, 58f, 0f), legR = LimbPose.foot(40f, 14f, knee = Vec3(1f, 0.2f, 0.1f)), legL = LimbPose.foot(40f, 14f, knee = Vec3(1f, 0.2f, 0.1f)))
        fun m(id: String) = EquipmentItem(id, EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R))
        val cases = listOf(
            "kettlebell" to (stand to listOf(EquipmentItem("k", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_R)), EquipmentItem("k2", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_L), length = 1f))),
            "ez bar" to (reach to listOf(EquipmentItem("e", EquipmentKind.EZ_BAR, Mount.Anchored(BodyAnchor.HANDS)))),
            "trap bar" to (stand to listOf(EquipmentItem("t", EquipmentKind.TRAP_BAR, Mount.Anchored(BodyAnchor.HANDS)))),
            "stick" to (reach to listOf(EquipmentItem("s", EquipmentKind.STICK, Mount.Anchored(BodyAnchor.HANDS)))),
            "smith" to (stand to listOf(EquipmentItem("sm", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(-8f, 0f, 0f))), EquipmentItem("b", EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.UPPER_BACK)))),
            "rack" to (stand to listOf(EquipmentItem("r", EquipmentKind.RACK, Mount.Fixed(Vec3(0f, 0f, 0f))))),
            "landmine" to (reach to listOf(EquipmentItem("lm", EquipmentKind.LANDMINE, Mount.Fixed(Vec3(-120f, 0f, 0f)), link = "end"), EquipmentItem("end", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HANDS)))),
            "band" to (reach to listOf(EquipmentItem("bd", EquipmentKind.BAND, Mount.Fixed(Vec3(120f, 100f, 0f)), size = 1f, link = "h"), m("h"))),
            "box" to (stand to listOf(EquipmentItem("bx", EquipmentKind.BOX, Mount.Fixed(Vec3(55f, 0f, 0f))))),
            "dip bars" to (stand to listOf(EquipmentItem("d", EquipmentKind.DIP_BARS, Mount.Fixed(Vec3(0f, 0f, 0f))))),
            "rings" to (reach to listOf(EquipmentItem("rg", EquipmentKind.RINGS, Mount.Fixed(Vec3(30f, 250f, 20f)), link = "h"), m("h"))),
            "suspension" to (reach to listOf(EquipmentItem("su", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(80f, 230f, 0f)), link = "h"), m("h"))),
            "med ball" to (reach to listOf(EquipmentItem("mb", EquipmentKind.MEDICINE_BALL, Mount.Anchored(BodyAnchor.HANDS)))),
            "stability ball" to (stand to listOf(EquipmentItem("sb", EquipmentKind.STABILITY_BALL, Mount.Fixed(Vec3(60f, 32f, 0f))))),
            "plate" to (reach to listOf(EquipmentItem("pl", EquipmentKind.PLATE, Mount.Anchored(BodyAnchor.HANDS)))),
            "sled" to (stand to listOf(EquipmentItem("sl", EquipmentKind.SLED, Mount.Fixed(Vec3(70f, 0f, 0f))))),
            "bike" to (sit to listOf(EquipmentItem("bk", EquipmentKind.STATIONARY_BIKE, Mount.Fixed(Vec3(20f, 0f, 0f))))),
            "rower" to (sit to listOf(EquipmentItem("rw", EquipmentKind.ROWER, Mount.Fixed(Vec3(40f, 0f, 0f))))),
            "treadmill" to (stand to listOf(EquipmentItem("tm", EquipmentKind.TREADMILL, Mount.Fixed(Vec3(0f, 0f, 0f))))),
            "foam roller" to (stand to listOf(EquipmentItem("fr", EquipmentKind.FOAM_ROLLER, Mount.Fixed(Vec3(50f, 7.5f, 0f))))),
            "ab wheel" to (stand to listOf(EquipmentItem("aw", EquipmentKind.AB_WHEEL, Mount.Fixed(Vec3(50f, 9f, 0f))))),
            "hyper bench" to (stand to listOf(EquipmentItem("hb", EquipmentKind.HYPER_BENCH, Mount.Fixed(Vec3(-60f, 0f, 0f))))),
            "machine seat 80" to (sit to listOf(EquipmentItem("ms", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(-2f, 0f, 0f)), angle = 80f), EquipmentItem("mf", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-50f, 0f, 0f)), length = 60f))),
            "machine pad" to (sit to listOf(EquipmentItem("mp", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.FOOT_R, Vec3(4f, 4f, -10f)), link = "pv"), EquipmentItem("pv", EquipmentKind.MARKER, Mount.Fixed(Vec3(24f, 52f, 20f))))),
            "leg press sled" to (sit to listOf(EquipmentItem("ls", EquipmentKind.MACHINE_SLED, Mount.Fixed(Vec3(70f, 60f, 0f)), angle = 45f))),
            "rope" to (reach to listOf(EquipmentItem("rp", EquipmentKind.ROPE, Mount.Anchored(BodyAnchor.HAND_R), size = 12f, link = "far"), EquipmentItem("far", EquipmentKind.MARKER, Mount.Fixed(Vec3(200f, 10f, 0f))))),
            "sandbag" to (reach to listOf(EquipmentItem("sg", EquipmentKind.SANDBAG, Mount.Anchored(BodyAnchor.HANDS)))),
            "wall" to (stand to listOf(EquipmentItem("w", EquipmentKind.WALL, Mount.Fixed(Vec3(30f, 0f, 0f))))),
            "incline bench 30" to (sit to listOf(EquipmentItem("ib", EquipmentKind.BENCH, Mount.Fixed(Vec3(0f, 0f, 0f)), angle = 30f))),
            "decline bench -20" to (sit to listOf(EquipmentItem("db", EquipmentKind.BENCH, Mount.Fixed(Vec3(0f, 0f, 0f)), angle = -20f))),
            "upright bench 85" to (sit to listOf(EquipmentItem("ub", EquipmentKind.BENCH, Mount.Fixed(Vec3(0f, 0f, 0f)), angle = 85f))),
        )
        val cell = 260
        val cols = 6
        val rows = (cases.size + cols - 1) / cols
        val img = BufferedImage(cell * cols, (cell + 20) * rows, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.color = Color(pal.background, true)
        g.fillRect(0, 0, img.width, img.height)
        for ((i, c) in cases.withIndex()) {
            val (name, pe) = c
            val (pose, eq) = pe
            val sk = PoseSolver.solve(pose, eq)
            val b = SceneBuilder(Camera(yaw = 24f, pitch = 10f), emptySet(), emptySet())
            val scene = b.build(sk)
            val cellImg = AwtSceneRenderer.render(scene, pal, scene.bounds(), cell, cell)
            g.drawImage(cellImg, (i % cols) * cell, (i / cols) * (cell + 20) + 20, null)
            g.color = Color(0xC9D1BE)
            g.font = Font(Font.SANS_SERIF, Font.PLAIN, 13)
            g.drawString(name, (i % cols) * cell + 6, (i / cols) * (cell + 20) + 15)
        }
        g.dispose()
        File(path!!).parentFile?.mkdirs()
        ImageIO.write(img, "png", File(path))
    }
}
