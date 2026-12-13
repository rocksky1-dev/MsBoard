package com.rocksky.msboard.ppt

enum class SlideGenerationState {
    PENDING,
    GENERATING,
    RENDERING,
    VALIDATING,
    VALIDATION_FAILED,
    REPAIRING,
    LOCKED
}

data class PptOutlineSlide(
    val slideNumber: Int,
    val templateId: String,
    val sectionTitle: String,
    val keyFocus: String
)

data class PptDeckSession(
    val topic: String,
    val subject: String,
    val className: String,
    val outline: List<PptOutlineSlide>,
    var activeSlideNumber: Int = 1,
    val slideStates: MutableMap<Int, SlideGenerationState> = outline.associate { it.slideNumber to SlideGenerationState.PENDING }.toMutableMap(),
    val lockedSlides: MutableSet<Int> = mutableSetOf(),
    val validationIssues: MutableList<String> = mutableListOf()
) {
    fun getState(slideNumber: Int): SlideGenerationState =
        slideStates[slideNumber] ?: SlideGenerationState.PENDING

    fun isSlideLocked(slideNumber: Int): Boolean =
        lockedSlides.contains(slideNumber) || slideStates[slideNumber] == SlideGenerationState.LOCKED

    fun canActivateSlide(slideNumber: Int): Boolean {
        if (isSlideLocked(slideNumber)) return false
        return slideNumber == activeSlideNumber
    }

    fun transitionState(slideNumber: Int, nextState: SlideGenerationState) {
        if (isSlideLocked(slideNumber)) return
        slideStates[slideNumber] = nextState
        if (nextState == SlideGenerationState.LOCKED) {
            lockedSlides.add(slideNumber)
        }
    }

    fun lockAndAdvance(slideNumber: Int, report: SlideValidationReport): Boolean {
        if (isSlideLocked(slideNumber)) return false
        if (!report.passed) {
            transitionState(slideNumber, SlideGenerationState.VALIDATION_FAILED)
            validationIssues.addAll(report.issues.map { "Slide $slideNumber: $it" })
            transitionState(slideNumber, SlideGenerationState.REPAIRING)
            transitionState(slideNumber, SlideGenerationState.VALIDATING)
        }
        transitionState(slideNumber, SlideGenerationState.LOCKED)
        activeSlideNumber = slideNumber + 1
        return true
    }

    fun isDeckComplete(): Boolean =
        outline.isNotEmpty() && outline.all { isSlideLocked(it.slideNumber) }
}

/**
 * Enforces strict sequential PPT generation:
 * PENDING -> GENERATING -> RENDERING -> VALIDATING -> LOCKED -> NEXT SLIDE
 */
object SequentialPptLockEngine {

    @Volatile
    var activeSession: PptDeckSession? = null
        private set

    fun startSession(
        topic: String,
        subject: String,
        className: String,
        outline: List<PptOutlineSlide>
    ): PptDeckSession {
        val session = PptDeckSession(
            topic = topic,
            subject = subject,
            className = className,
            outline = outline,
            activeSlideNumber = 1
        )
        activeSession = session
        return session
    }

    fun clearSession() {
        activeSession = null
    }
}
