package com.fays.slixer.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ConversationTest {
    @Test fun scopesKeepAnonymousEnvironmentDistinct() {
        val general = Conversation("g", "acct", ConversationScope.GENERAL_DM, "Friend", 1)
        val anonymous = Conversation("a", "acct", ConversationScope.ANONYMOUS, "Anonymous", 1)
        assertEquals(ConversationScope.GENERAL_DM, general.scope)
        assertEquals(ConversationScope.ANONYMOUS, anonymous.scope)
    }
}
