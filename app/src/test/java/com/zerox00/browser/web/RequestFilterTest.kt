package com.zerox00.browser.web

import com.zerox00.browser.sites.BlockRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RequestFilterTest {
    private val all = BlockRules(images = true, video = true, ads = true)
    private val none = BlockRules()

    @Test
    fun adHostsAndSubdomainsAreBlockedOnlyWhenAdsOn() {
        assertTrue(RequestFilter.blocks("ads.doubleclick.net", "/x", null, BlockRules(ads = true)))
        assertTrue(RequestFilter.blocks("doubleclick.net", "/", null, BlockRules(ads = true)))
        assertFalse(RequestFilter.blocks("doubleclick.net", "/", null, none))
        assertFalse(RequestFilter.blocks("notdoubleclick.net", "/", null, all))
    }

    @Test
    fun imagesBlockedByExtensionOrAcceptButSvgKept() {
        val rules = BlockRules(images = true)
        assertTrue(RequestFilter.blocks("cdn.example.com", "/a/b.JPG", null, rules))
        assertTrue(RequestFilter.blocks("cdn.example.com", "/a/b", "image/avif,image/webp,*/*", rules))
        assertFalse(RequestFilter.blocks("cdn.example.com", "/icon.svg", "image/svg+xml", rules))
        assertFalse(RequestFilter.blocks("cdn.example.com", "/app.js", "*/*", rules))
        assertFalse(RequestFilter.blocks("cdn.example.com", "/a.jpg", null, none))
    }

    @Test
    fun imagesWithOddExtensionsAreStillBlockedByAccept() {
        val rules = BlockRules(images = true)
        assertTrue(RequestFilter.blocks("cdn.example.com", "/pic.php", "image/avif,image/webp,*/*", rules))
        assertTrue(RequestFilter.blocks("cdn.example.com", "/media/abc.ashx", "image/*", rules))
        assertFalse(RequestFilter.blocks("cdn.example.com", "/pic.svg", "image/svg+xml,image/*", rules))
        assertFalse(RequestFilter.blocks("cdn.example.com", "/api/data.json", "application/json", rules))
    }

    @Test
    fun streamSegmentsAreBlockedButSourceFilesAreNot() {
        val rules = BlockRules(video = true)
        assertTrue(RequestFilter.blocks("v.example.com", "/live/seg-12.ts", "*/*", rules))
        assertTrue(RequestFilter.blocks("v.example.com", "/live/chunk_001.ts", null, rules))
        assertTrue(RequestFilter.blocks("v.example.com", "/live/12.ts", null, rules))
        assertFalse(RequestFilter.blocks("v.example.com", "/src/main.ts", "*/*", rules))
        assertFalse(RequestFilter.blocks("v.example.com", "/live/seg-12.ts", "*/*", none))
    }

    @Test
    fun videoBlockedButAudioKept() {
        val rules = BlockRules(video = true)
        assertTrue(RequestFilter.blocks("v.example.com", "/clip.mp4", "*/*", rules))
        assertTrue(RequestFilter.blocks("v.example.com", "/live/index.m3u8", null, rules))
        assertTrue(RequestFilter.blocks("v.example.com", "/stream", "video/webm", rules))
        assertFalse(RequestFilter.blocks("v.example.com", "/voice.ogg", "audio/ogg", rules))
        assertFalse(RequestFilter.blocks("v.example.com", "/clip.mp4", "*/*", none))
    }

    @Test
    fun assetHostIsNeverBlocked() {
        assertFalse(RequestFilter.blocks(RequestFilter.ASSET_HOST, "/assets/x.png", "image/png", all))
    }
}
