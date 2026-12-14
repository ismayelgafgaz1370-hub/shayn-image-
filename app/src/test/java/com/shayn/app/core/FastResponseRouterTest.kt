package com.shayn.app.core

import com.shayn.app.llm.ShaynMemoryStore
import org.junit.Assert.assertEquals
import org.junit.Test

class FastResponseRouterTest {
    private val memory = ShaynMemoryStore.inMemoryForTests()
    private val router = FastResponseRouter(memory)

    @Test fun naturalConversationIsFastRouted() {
        assertEquals("greeting", router.resolve("سلام؟")?.kind)
        assertEquals("conversation", router.resolve("خیلی خوب")?.kind)
    }

    @Test fun capabilityQuestionIsAnsweredWithoutModel() {
        assertEquals("capability", router.resolve("چه کارهایی بلدی؟")?.kind)
    }

    @Test fun arithmeticRemainsFastAndDeterministic() {
        assertEquals("calculation", router.resolve("۱۲ × ۳")?.kind)
        assertEquals("36", router.resolve("۱۲ × ۳")?.text)
    }
}
