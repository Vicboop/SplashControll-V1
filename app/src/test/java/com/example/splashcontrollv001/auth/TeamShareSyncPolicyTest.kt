package com.example.splashcontrollv001.auth

import org.junit.Assert.*
import org.junit.Test

class TeamShareSyncPolicyTest {
    @Test fun teamLinkIncludesNewTimesFromAnyMember() {
        assertTrue(shouldSyncTeamShare(true, null, setOf("a")))
        assertTrue(shouldSyncTeamShare(true, null, setOf("a", "b")))
    }
    @Test fun personalLinkOnlyUpdatesForItsSelectedAthlete() {
        assertTrue(shouldSyncTeamShare(true, "a", setOf("a")))
        assertTrue(shouldSyncTeamShare(true, "a", setOf("a", "b")))
        assertFalse(shouldSyncTeamShare(true, "a", setOf("b")))
    }
    @Test fun disabledLinksAndEmptyChangesNeverUpload() {
        assertFalse(shouldSyncTeamShare(false, null, setOf("a")))
        assertFalse(shouldSyncTeamShare(false, "a", null))
        assertFalse(shouldSyncTeamShare(true, null, emptySet()))
        assertFalse(shouldSyncTeamShare(true, "a", emptySet()))
    }
    @Test fun manualAndStartupRefreshesUseTheExistingLinkScope() {
        assertTrue(shouldSyncTeamShare(true, "a", null))
        assertTrue(shouldSyncTeamShare(true, null, null))
    }
    @Test fun groupChangesDoNotTriggerUploadsForOtherClasses() {
        assertTrue(shouldSyncGroupShare(true, setOf("a"), setOf("a")))
        assertFalse(shouldSyncGroupShare(true, setOf("a"), setOf("b")))
        assertTrue(shouldSyncGroupShare(true, emptySet(), null))
        assertFalse(shouldSyncGroupShare(false, setOf("a"), null))
    }
}
