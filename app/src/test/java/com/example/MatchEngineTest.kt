package com.example

import com.example.data.SeedData
import com.example.engine.FormationLayout
import com.example.engine.MatchEngine
import com.example.engine.MatchInput
import com.example.engine.MatchModeType
import com.example.engine.MatchPhase
import com.example.engine.TacticalMentality
import com.example.engine.TrainingDrillType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchEngineTest {
    @Test
    fun allFormationsHave11UniqueSlots() {
        assertEquals(8, FormationLayout.supportedFormations.size)
        for (formation in FormationLayout.supportedFormations) {
            val slots = FormationLayout.slotsFor(formation)
            assertEquals("Formation $formation must have 11 slots", 11, slots.size)
            assertEquals(0, slots.first().slotIndex)
            assertEquals("GK", slots.first().positionGroup)
        }
    }

    @Test
    fun matchEngineStepsWithoutNaNAndReachesHalftime() {
        val engine = MatchEngine()
        val club = SeedData.initialClub().copy(halfSeconds = 15)
        val players = SeedData.initialPlayers().filter { it.isOwned }
        val starters = players.filter { it.isStarter }.sortedBy { it.slotIndex }
        val bench = players.filter { !it.isStarter }
        val opponent = SeedData.initialLeagueTeams(club.clubName, club.clubCode).first { !it.isUserTeam }

        var state = engine.createInitialMatch(club, starters, bench, opponent)
        assertEquals(22, state.players.size)
        assertEquals(MatchPhase.KICKOFF_COUNTDOWN, state.phase)

        // Simulate up to 45 seconds at 60Hz so goal celebrations / VAR / set pieces never starve the 15s half
        var i = 0
        while (i < 45 * 60 && state.phase != MatchPhase.HALFTIME) {
            val input = MatchInput(joyX = if (i % 120 < 60) 0.5f else -0.5f, joyY = -0.8f, sprintPressed = i % 3 == 0)
            state = engine.step(state, input, 1f / 60f)
            assertFalse("Ball X became NaN", state.ball.x.isNaN())
            assertFalse("Ball Y became NaN", state.ball.y.isNaN())
            assertFalse("Ball Z became NaN", state.ball.z.isNaN())
            assertFalse("Camera X became NaN", state.cameraX.isNaN())
            assertFalse("Camera Y became NaN", state.cameraY.isNaN())
            i++
        }

        assertEquals(MatchPhase.HALFTIME, state.phase)
        assertTrue("Replay buffer should record frames", state.replayFrames.isNotEmpty())
    }

    @Test
    fun passShotAndSkillMoveUpdateMatchState() {
        val engine = MatchEngine()
        val club = SeedData.initialClub()
        val players = SeedData.initialPlayers().filter { it.isOwned }
        val starters = players.filter { it.isStarter }.sortedBy { it.slotIndex }
        val bench = players.filter { !it.isStarter }
        val opponent = SeedData.initialLeagueTeams(club.clubName, club.clubCode).first { !it.isUserTeam }

        var state = engine.createInitialMatch(club, starters, bench, opponent)
        repeat(80) { state = engine.step(state, MatchInput(joyY = -1f), 1f / 60f) }

        val striker = state.players.first { it.isUserTeam && it.position == "FWD" }
        state = state.copy(
            controlledPlayerId = striker.id,
            ball = state.ball.copy(carrierId = striker.id, x = striker.x, y = striker.y),
        )

        val afterSkill = engine.triggerSkillMove(state, MatchInput(joyX = 0.5f, joyY = -0.5f))
        assertTrue(afterSkill.players.first { it.id == striker.id }.skillTimer > 0f)

        val afterPass = engine.triggerPass(state, MatchInput(joyX = 0.2f, joyY = -1f), isThroughBall = false)
        assertEquals(null, afterPass.ball.carrierId)
        assertTrue(afterPass.ball.vx != 0f || afterPass.ball.vy != 0f)
        assertEquals(1, afterPass.stats.userPasses)

        val charging = engine.beginShotCharge(state)
        assertTrue(charging.isChargingShot)
        val afterShot = engine.releaseShot(charging.copy(shotCharge = 0.85f), MatchInput(joyX = 0.3f, joyY = -1f))
        assertFalse(afterShot.isChargingShot)
        assertEquals(1, afterShot.stats.userShots)

        val attacking = engine.setTacticalMentality(afterShot, TacticalMentality.ATTACKING)
        assertEquals(TacticalMentality.ATTACKING, attacking.tactics)
    }

    @Test
    fun playablePenaltyLabDrillRunsRealPhysicsAndCompletes() {
        val engine = MatchEngine()
        val club = SeedData.initialClub()
        val players = SeedData.initialPlayers().filter { it.isOwned }
        val starters = players.filter { it.isStarter }.sortedBy { it.slotIndex }
        val bench = players.filter { !it.isStarter }
        val opponent = SeedData.initialLeagueTeams(club.clubName, club.clubCode).first { !it.isUserTeam }

        var state = engine.createInitialMatch(
            club = club,
            starters = starters,
            bench = bench,
            opponent = opponent,
            modeType = MatchModeType.TRAINING_DRILL,
            trainingDrill = TrainingDrillType.PENALTY_LAB,
        )
        assertEquals(MatchPhase.PENALTY_SHOOTOUT, state.phase)

        var ticks = 0
        while (state.phase != MatchPhase.FULL_TIME && ticks < 30 * 60) {
            if (!state.penaltyBallInFlight && state.penaltyAwaitTimer <= 0f && state.penaltyKickingForUser) {
                state = engine.takePenaltyKick(state, aimLeftCenterRight = if (ticks % 2 == 0) 1 else -1)
            }
            state = engine.step(state, MatchInput(), 1f / 60f)
            ticks++
        }

        assertEquals(MatchPhase.FULL_TIME, state.phase)
    }
}
