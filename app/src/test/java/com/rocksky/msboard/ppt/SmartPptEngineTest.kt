package com.rocksky.msboard.ppt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SmartPptEngineTest {

    @Test
    fun testResponsiveViewportPreservesAspectRatioAcrossDisplays() {
        val displays = listOf(
            1920f to 1080f, // 16:9 smartboard
            2560f to 1600f, // 16:10 tablet
            1600f to 1200f, // 4:3 display
            3440f to 1440f, // Ultra-wide screen
            1080f to 2400f  // Portrait Android phone
        )
        val slideRatio = 1280f / 720f
        for ((vw, vh) in displays) {
            val rect = ResponsiveSlideViewport.computeFitRect(vw, vh, 1280f, 720f)
            assertTrue("Width must fit viewport", rect.widthPx <= vw + 0.5f)
            assertTrue("Height must fit viewport", rect.heightPx <= vh + 0.5f)
            assertTrue("Centered X >= 0", rect.leftPx >= -0.5f)
            assertTrue("Centered Y >= 0", rect.topPx >= -0.5f)
            if (vw >= vh) {
                assertTrue("Landscape fills width", abs(rect.widthPx - vw) < 0.5f)
                assertTrue("Landscape fills height", abs(rect.heightPx - vh) < 0.5f)
            } else {
                val renderedRatio = rect.widthPx / rect.heightPx
                assertTrue("Portrait aspect ratio preserved", abs(renderedRatio - slideRatio) < 0.01f)
            }
        }
    }

    @Test
    fun testSequentialSlideGenerationLockEnforcesOrder() {
        val outline = (1..5).map { idx ->
            PptOutlineSlide(idx, "tpl_01_topic_intro", "Slide $idx", "Focus $idx")
        }
        val session = SequentialPptLockEngine.startSession("Biology", "Science", "Class 9", outline)
        assertTrue(session.canActivateSlide(1))
        assertFalse("Cannot skip to slide 2 before slide 1 is locked", session.canActivateSlide(2))

        session.transitionState(1, SlideGenerationState.GENERATING)
        session.transitionState(1, SlideGenerationState.RENDERING)
        session.transitionState(1, SlideGenerationState.VALIDATING)
        assertTrue(session.lockAndAdvance(1, SlideValidationReport(true, emptyList())))

        assertEquals(SlideGenerationState.LOCKED, session.getState(1))
        assertFalse("Locked slide 1 cannot be reactivated", session.canActivateSlide(1))
        assertTrue("Slide 2 is now active", session.canActivateSlide(2))
        SequentialPptLockEngine.clearSession()
    }

    @Test
    fun testAllTemplatesHaveValidNonOverlappingPlaceholders() {
        val allTemplates = PptTemplateRegistry.templates + PptTemplateRegistry.quizTemplate
        assertEquals(16, allTemplates.size)
        for (spec in allTemplates) {
            assertTrue("${spec.id} must have placeholders", spec.placeholders.isNotEmpty())
            for (i in spec.placeholders.indices) {
                val a = spec.placeholders[i]
                assertTrue("${spec.id}.${a.id} x/w in bounds", a.xNorm >= 0f && a.xNorm + a.wNorm <= 1.001f)
                assertTrue("${spec.id}.${a.id} y/h in bounds", a.yNorm >= 0f && a.yNorm + a.hNorm <= 1.001f)
                assertTrue("${spec.id}.${a.id} readable font", a.minFontSizePt >= 9 && a.fontSizePt >= a.minFontSizePt)
                for (j in i + 1 until spec.placeholders.size) {
                    val b = spec.placeholders[j]
                    val overlapX = a.xNorm < b.xNorm + b.wNorm && a.xNorm + a.wNorm > b.xNorm
                    val overlapY = a.yNorm < b.yNorm + b.hNorm && a.yNorm + a.hNorm > b.yNorm
                    assertFalse("${spec.id}: ${a.id} overlaps ${b.id}", overlapX && overlapY)
                }
            }
        }
    }
}
