package com.example.engine

data class FormationSlot(
    val slotIndex: Int,
    val roleLabel: String,
    val positionGroup: String,
    val pitchX: Float,
    val pitchY: Float,
)

object FormationLayout {
    val supportedFormations = listOf(
        "4-3-3",
        "4-2-3-1",
        "4-4-2",
        "3-5-2",
        "4-1-2-1-2",
        "3-4-3",
        "5-3-2",
        "4-5-1",
    )

    fun slotsFor(formation: String): List<FormationSlot> = when (formation) {
        "4-4-2" -> listOf(
            FormationSlot(0, "GK", "GK", 0.50f, 0.91f),
            FormationSlot(1, "LB", "DEF", 0.16f, 0.74f),
            FormationSlot(2, "LCB", "DEF", 0.38f, 0.77f),
            FormationSlot(3, "RCB", "DEF", 0.62f, 0.77f),
            FormationSlot(4, "RB", "DEF", 0.84f, 0.74f),
            FormationSlot(5, "LM", "MID", 0.16f, 0.50f),
            FormationSlot(6, "LCM", "MID", 0.39f, 0.55f),
            FormationSlot(7, "RCM", "MID", 0.61f, 0.55f),
            FormationSlot(8, "RM", "MID", 0.84f, 0.50f),
            FormationSlot(9, "LST", "FWD", 0.36f, 0.27f),
            FormationSlot(10, "RST", "FWD", 0.64f, 0.27f),
        )
        "3-5-2" -> listOf(
            FormationSlot(0, "GK", "GK", 0.50f, 0.91f),
            FormationSlot(1, "LCB", "DEF", 0.26f, 0.76f),
            FormationSlot(2, "CB", "DEF", 0.50f, 0.78f),
            FormationSlot(3, "RCB", "DEF", 0.74f, 0.76f),
            FormationSlot(4, "LWB", "MID", 0.14f, 0.53f),
            FormationSlot(5, "LCM", "MID", 0.35f, 0.57f),
            FormationSlot(6, "CAM", "MID", 0.50f, 0.43f),
            FormationSlot(7, "RCM", "MID", 0.65f, 0.57f),
            FormationSlot(8, "RWB", "MID", 0.86f, 0.53f),
            FormationSlot(9, "LST", "FWD", 0.37f, 0.25f),
            FormationSlot(10, "RST", "FWD", 0.63f, 0.25f),
        )
        "4-2-3-1" -> listOf(
            FormationSlot(0, "GK", "GK", 0.50f, 0.91f),
            FormationSlot(1, "LB", "DEF", 0.16f, 0.75f),
            FormationSlot(2, "LCB", "DEF", 0.38f, 0.78f),
            FormationSlot(3, "RCB", "DEF", 0.62f, 0.78f),
            FormationSlot(4, "RB", "DEF", 0.84f, 0.75f),
            FormationSlot(5, "LDM", "MID", 0.37f, 0.60f),
            FormationSlot(6, "RDM", "MID", 0.63f, 0.60f),
            FormationSlot(7, "LAM", "MID", 0.20f, 0.39f),
            FormationSlot(8, "CAM", "MID", 0.50f, 0.41f),
            FormationSlot(9, "RAM", "MID", 0.80f, 0.39f),
            FormationSlot(10, "ST", "FWD", 0.50f, 0.23f),
        )
        "4-1-2-1-2" -> listOf(
            FormationSlot(0, "GK", "GK", 0.50f, 0.91f),
            FormationSlot(1, "LB", "DEF", 0.16f, 0.75f),
            FormationSlot(2, "LCB", "DEF", 0.38f, 0.78f),
            FormationSlot(3, "RCB", "DEF", 0.62f, 0.78f),
            FormationSlot(4, "RB", "DEF", 0.84f, 0.75f),
            FormationSlot(5, "CDM", "MID", 0.50f, 0.63f),
            FormationSlot(6, "LM", "MID", 0.22f, 0.49f),
            FormationSlot(7, "RM", "MID", 0.78f, 0.49f),
            FormationSlot(8, "CAM", "MID", 0.50f, 0.39f),
            FormationSlot(9, "LST", "FWD", 0.36f, 0.24f),
            FormationSlot(10, "RST", "FWD", 0.64f, 0.24f),
        )
        "3-4-3" -> listOf(
            FormationSlot(0, "GK", "GK", 0.50f, 0.91f),
            FormationSlot(1, "LCB", "DEF", 0.25f, 0.76f),
            FormationSlot(2, "CB", "DEF", 0.50f, 0.78f),
            FormationSlot(3, "RCB", "DEF", 0.75f, 0.76f),
            FormationSlot(4, "LM", "MID", 0.16f, 0.52f),
            FormationSlot(5, "LCM", "MID", 0.39f, 0.55f),
            FormationSlot(6, "RCM", "MID", 0.61f, 0.55f),
            FormationSlot(7, "RM", "MID", 0.84f, 0.52f),
            FormationSlot(8, "LW", "FWD", 0.20f, 0.28f),
            FormationSlot(9, "ST", "FWD", 0.50f, 0.23f),
            FormationSlot(10, "RW", "FWD", 0.80f, 0.28f),
        )
        "5-3-2" -> listOf(
            FormationSlot(0, "GK", "GK", 0.50f, 0.91f),
            FormationSlot(1, "LWB", "DEF", 0.13f, 0.70f),
            FormationSlot(2, "LCB", "DEF", 0.32f, 0.78f),
            FormationSlot(3, "CB", "DEF", 0.50f, 0.80f),
            FormationSlot(4, "RCB", "DEF", 0.68f, 0.78f),
            FormationSlot(5, "RWB", "DEF", 0.87f, 0.70f),
            FormationSlot(6, "LCM", "MID", 0.30f, 0.52f),
            FormationSlot(7, "CM", "MID", 0.50f, 0.56f),
            FormationSlot(8, "RCM", "MID", 0.70f, 0.52f),
            FormationSlot(9, "LST", "FWD", 0.37f, 0.26f),
            FormationSlot(10, "RST", "FWD", 0.63f, 0.26f),
        )
        "4-5-1" -> listOf(
            FormationSlot(0, "GK", "GK", 0.50f, 0.91f),
            FormationSlot(1, "LB", "DEF", 0.16f, 0.75f),
            FormationSlot(2, "LCB", "DEF", 0.38f, 0.78f),
            FormationSlot(3, "RCB", "DEF", 0.62f, 0.78f),
            FormationSlot(4, "RB", "DEF", 0.84f, 0.75f),
            FormationSlot(5, "LM", "MID", 0.15f, 0.48f),
            FormationSlot(6, "LCM", "MID", 0.34f, 0.56f),
            FormationSlot(7, "CAM", "MID", 0.50f, 0.42f),
            FormationSlot(8, "RCM", "MID", 0.66f, 0.56f),
            FormationSlot(9, "RM", "MID", 0.85f, 0.48f),
            FormationSlot(10, "ST", "FWD", 0.50f, 0.23f),
        )
        else -> listOf( // "4-3-3"
            FormationSlot(0, "GK", "GK", 0.50f, 0.91f),
            FormationSlot(1, "LB", "DEF", 0.16f, 0.74f),
            FormationSlot(2, "LCB", "DEF", 0.38f, 0.77f),
            FormationSlot(3, "RCB", "DEF", 0.62f, 0.77f),
            FormationSlot(4, "RB", "DEF", 0.84f, 0.74f),
            FormationSlot(5, "LCM", "MID", 0.27f, 0.54f),
            FormationSlot(6, "CM", "MID", 0.50f, 0.58f),
            FormationSlot(7, "RCM", "MID", 0.73f, 0.54f),
            FormationSlot(8, "LW", "FWD", 0.20f, 0.29f),
            FormationSlot(9, "ST", "FWD", 0.50f, 0.24f),
            FormationSlot(10, "RW", "FWD", 0.80f, 0.29f),
        )
    }

    fun divisionLabel(division: Int): String = when (division) {
        1 -> "Division 3"
        2 -> "Division 2"
        3 -> "Division 1"
        else -> "Elite Cup"
    }
}
