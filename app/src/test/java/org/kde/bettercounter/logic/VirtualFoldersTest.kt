package org.kde.bettercounter.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VirtualFoldersTest {
    private val names = listOf("A/One", "Root", "A/Sub/Two", "AB/One", "A/Three")
    private val folders = VirtualFolders("/")

    @Test
    fun newCounterPrefixIncludesTheEntirePathAndTrailingSeparator() {
        val custom = VirtualFolders("::")
        assertEquals("", custom.counterPrefix)
        custom.open("Health")
        custom.open("Daily")
        assertEquals("Health::Daily::", custom.counterPrefix)
        custom.up()
        assertEquals("Health::", custom.counterPrefix)
    }

    @Test
    fun rootShowsDistinctFoldersAndDirectCounters() {
        val root = folders.list(names)
        assertEquals("/", folders.title)
        assertEquals(listOf("A", "AB"), root.folders)
        assertEquals(listOf("Root"), root.counters)
    }

    @Test
    fun navigationKeepsFullCounterKeysAndShortensOnlyLabels() {
        folders.open("A")
        val first = folders.list(names)
        assertEquals(listOf("Sub"), first.folders)
        assertEquals(listOf("A/One", "A/Three"), first.counters)
        assertEquals("One", folders.displayName(first.counters.first()))

        folders.open("Sub")
        assertEquals("A/Sub", folders.title)
        assertEquals(listOf("A/Sub/Two"), folders.list(names).counters)
        folders.up()
        assertEquals("A", folders.title)
        folders.up()
        assertEquals("A/One", folders.displayName("A/One"))
    }

    @Test
    fun deletingLastChildReturnsToNearestExistingAncestor() {
        folders.showCounter("A/Sub/Two")
        assertEquals(listOf("A/One", "A/Three"), folders.list(names - "A/Sub/Two").counters)
        assertEquals("A", folders.title)
        folders.list(emptyList())
        assertEquals("/", folders.title)
    }

    @Test
    fun separatorIsLiteralAndCanHaveMultipleCharacters() {
        val custom = VirtualFolders(".*")
        val counters = listOf("A.*One", "A.*Sub.*Two", "Root")
        custom.open("A")
        val listing = custom.list(counters)
        assertEquals(listOf("Sub"), listing.folders)
        assertEquals(listOf("A.*One"), listing.counters)
    }

    @Test
    fun emptyPathComponentsRemainAccessibleAtRoot() {
        val literal = listOf("/Leading", "Trailing/", "A//B")
        assertEquals(literal, folders.list(literal).counters)
    }

    @Test
    fun globalSearchMatchesFullNamesAndClearingItRestoresTheFolder() {
        folders.open("A")
        val filter = CounterFilter()
        filter.update("one")
        assertNull(filter.activeFolder(folders))
        assertEquals(listOf("A/One", "AB/One"), filter.filter(names))

        filter.update("^AB/", regexEnabled = true)
        assertNull(filter.activeFolder(folders))
        assertEquals(listOf("AB/One"), filter.filter(names))
        assertEquals(CounterFilter.Update.Invalid, filter.update("[", regexEnabled = true))
        assertNull(filter.activeFolder(folders))
        assertEquals(listOf("AB/One"), filter.filter(names))

        filter.update("")
        val restored = requireNotNull(filter.activeFolder(folders))
        assertEquals("A/", restored.counterPrefix)
        assertEquals(listOf("A/One", "A/Three"), restored.list(names).counters)
    }

    @Test
    fun disabledFoldersKeepTheFlatList() {
        val filter = CounterFilter()
        assertNull(filter.activeFolder(null))
        assertEquals(names, filter.filter(names))
    }

    @Test
    fun restoredPathShowsOnlyDirectChildren() {
        val restored = VirtualFolders("/", listOf("A", "Sub"))
        assertEquals(listOf("A/Sub/Two"), restored.list(names).counters)
        assertEquals("A/Sub/", restored.counterPrefix)
    }

    @Test
    fun movingCounterToAnotherFolderUpdatesPrefixAndLabel() {
        folders.open("A")
        folders.showCounter("AB/One")
        assertEquals("AB/", folders.counterPrefix)
        assertEquals("One", folders.displayName("AB/One"))
        folders.showCounter("Root")
        assertEquals("", folders.counterPrefix)
    }

    @Test
    fun prefilledPrefixRequiresANameButCanBeReplaced() {
        val prefix = "Health::Daily::"
        assertTrue(isCounterNameMissing(prefix, prefix))
        assertTrue(isCounterNameMissing(prefix + "  ", prefix))
        assertTrue(isCounterNameMissing("  ", prefix))
        assertFalse(isCounterNameMissing(prefix + "Water", prefix))
        assertFalse(isCounterNameMissing("Water", prefix))
    }

    @Test
    fun reorderingPreservesRootSiblingAndNestedCounterPositions() {
        folders.open("A")
        val reordered = folders.list(names).counters.reversed()
        assertEquals(
            listOf("A/Three", "Root", "A/Sub/Two", "AB/One", "A/One"),
            reorderVisibleCounters(names, reordered)
        )
    }
}
