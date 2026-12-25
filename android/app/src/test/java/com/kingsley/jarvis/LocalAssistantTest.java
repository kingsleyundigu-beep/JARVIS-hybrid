package com.kingsley.jarvis;

import org.junit.Test;
import static org.junit.Assert.*;

public class LocalAssistantTest {
    @Test public void calculatesWithOperatorPrecedence() {
        LocalAssistant.Result result = LocalAssistant.respond("calculate 2 + 3 * 4");
        assertNotNull(result);
        assertTrue(result.reply.contains("14"));
    }

    @Test public void rejectsDivisionByZero() {
        LocalAssistant.Result result = LocalAssistant.respond("calculate 10 / 0");
        assertNotNull(result);
        assertTrue(result.reply.toLowerCase().contains("could not safely parse"));
    }

    @Test public void createsBoundedCountdown() {
        LocalAssistant.Result result = LocalAssistant.respond("set a timer for 5 minutes");
        assertNotNull(result);
        assertEquals(300000L, result.timerMillis);
    }

    @Test public void startsCountdownUsingNaturalPhrasing() {
        LocalAssistant.Result result = LocalAssistant.respond("start a countdown for 2 minutes");
        assertNotNull(result);
        assertEquals(120000L, result.timerMillis);
    }

    @Test public void doesNotMisclassifyGeneralQuestionsAsTimeOrDate() {
        assertNull(LocalAssistant.respond("what should I study today?"));
        assertNull(LocalAssistant.respond("what time should I leave?"));
    }

    @Test public void rejectsCountdownLongerThanOneDay() {
        LocalAssistant.Result result = LocalAssistant.respond("set a timer for 25 hours");
        assertNotNull(result);
        assertEquals(0L, result.timerMillis);
        assertTrue(result.reply.contains("24 hours"));
    }

    @Test public void ignoresUnknownRequestsInsteadOfPretending() {
        assertNull(LocalAssistant.respond("send an email to my teacher"));
    }

    @Test public void handlesTimeAndDateOffline() {
        assertNotNull(LocalAssistant.respond("what time is it"));
        assertNotNull(LocalAssistant.respond("what is today's date"));
    }
}
