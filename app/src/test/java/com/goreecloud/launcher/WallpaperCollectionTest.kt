package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class WallpaperCollectionTest {
    @Test fun categoriesPartitionStableCatalogIndices(){
        val categories=WallpaperCollection.categories
        assertEquals(5,categories.size)
        assertEquals(WallpaperCollection.designs.indices.toList(),WallpaperCollection.indices(null))
        val grouped=categories.flatMap{WallpaperCollection.indices(it)}
        assertEquals(WallpaperCollection.designs.indices.toList(),grouped.sorted())
        assertEquals(grouped.size,grouped.distinct().size)
        assertTrue(categories.all{WallpaperCollection.indices(it).isNotEmpty()})
        assertTrue(WallpaperCollection.indices("unknown").isEmpty())
    }
    @Test fun technologyArtworkRetainsExistingSlotIds(){
        assertEquals(listOf(3,8,16),WallpaperCollection.indices("Technology"))
        assertEquals(listOf("Midnight Rack","Copper Patchbay","Silicon Core"),WallpaperCollection.indices("Technology").map{WallpaperCollection.designs[it].name})
        assertTrue(WallpaperCollection.indices("Space").isEmpty())
    }
    @Test fun catalogAppendsTenOriginalDesignsWithoutRenumberingExistingEntries() {
        val designs=WallpaperCollection.designs
        assertEquals(28,designs.size)
        assertEquals(listOf("Blue Hour","Dune Light","Northern Lights","Midnight Rack","Glacier","Forest Mist","Ocean Current","Copper Fold","Copper Patchbay","Quiet Horizon"),designs.take(10).map{it.name})
        assertEquals(28,designs.map{it.name}.toSet().size)
        assertEquals(28,designs.map{it.palette to it.style}.toSet().size)
        assertTrue(designs.all{it.palette.size==4 && it.palette.all{color->color.matches(Regex("#[0-9a-fA-F]{6}"))} && it.style in 0..17})
        assertEquals(setOf(5,6,7,8,9),designs.subList(10,20).map{it.style}.filter{it>=5}.toSet())
    }
    @Test fun eachProfileHasFourteenDesignsAndNoneIsShared(){
        assertEquals(14,WallpaperCollection.personal.size);assertEquals(14,WallpaperCollection.work.size)
        assertEquals(WallpaperCollection.designs.indices.toList(),(WallpaperCollection.personal+WallpaperCollection.work).sorted())
    }
}
