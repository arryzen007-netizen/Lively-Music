/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.data.source

import com.ryzen.livelymusic.data.model.AppThemePreset
import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.formatBytes
import com.ryzen.livelymusic.data.model.formatDurationMs
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

class SpotifyImportRepositoryTest {
    private val onlineSource = OnlineMusicSource(OkHttpClient())
    private val repo = SpotifyImportRepository(OkHttpClient(), onlineSource)

    @Test
    fun resolveSpotifyResource_parsesPlaylistAlbumTrackUrlsAndUris() {
        assertEquals(
            "playlist" to "37i9dQZF1DXcBWIGoYBM5M",
            repo.resolveSpotifyResource("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=abc123"),
        )
        assertEquals(
            "album" to "4aawyAB9vmqN3uQ7FjRGTy",
            repo.resolveSpotifyResource("https://open.spotify.com/intl-in/album/4aawyAB9vmqN3uQ7FjRGTy"),
        )
        assertEquals(
            "track" to "0KZi2EIPlUGzm75Mcp9MGo",
            repo.resolveSpotifyResource("spotify:track:0KZi2EIPlUGzm75Mcp9MGo"),
        )
    }

    @Test
    fun parseNextDataEntity_extractsPlaylistAndTracks() {
        val sampleHtml = """
            <html><head><script id="__NEXT_DATA__" type="application/json">
            {
              "props": {
                "pageProps": {
                  "state": {
                    "data": {
                      "entity": {
                        "type": "playlist",
                        "name": "Night Glass Mix",
                        "subtitle": "ryzen",
                        "trackList": [
                          {"title": "Midnight City", "subtitle": "M83", "duration": 243000},
                          {"title": "Resonance", "subtitle": "HOME", "duration": 212000}
                        ]
                      }
                    }
                  }
                }
              }
            }
            </script></head></html>
        """.trimIndent()

        val raw = repo.extractNextDataJson(sampleHtml)!!
        val parsed = repo.parseNextDataEntity(raw, "playlist")
        assertEquals("Night Glass Mix", parsed.title)
        assertEquals(2, parsed.seeds.size)
        assertEquals("Midnight City", parsed.seeds[0].title)
        assertEquals("M83", parsed.seeds[0].artist)
        assertEquals(243000L, parsed.seeds[0].durationMs)
    }

    @Test
    fun formatDurationMs_andModels_workCorrectly() {
        assertEquals("0:00", formatDurationMs(0L))
        assertEquals("4:03", formatDurationMs(243_000L))
        assertEquals("1:01:05", formatDurationMs(3_665_000L))
        assertEquals("0 MB", formatBytes(0L))
        assertEquals("64.0 MB", formatBytes(64L * 1024L * 1024L))
        assertEquals(6, AppThemePreset.entries.size)
        assertEquals(320, AudioQualityPref.HIGH.targetBitrateKbps)
    }

    @Test
    fun hqCatalogSource_parsesAndRanks320KbpsStreams() {
        val hq = HqCatalogSource(OkHttpClient())
        val sampleJson = """
            {
              "id": "pizXlfUB",
              "name": "Blinding Lights &amp; Neon",
              "primaryArtists": "The Weeknd",
              "duration": "200",
              "album": {"name": "After Hours"},
              "image": [{"quality": "500x500", "link": "https://c.saavncdn.com/art.jpg"}],
              "downloadUrl": [
                {"quality": "96kbps", "link": "https://aac.saavncdn.com/test_96.mp4"},
                {"quality": "160kbps", "link": "https://aac.saavncdn.com/test_160.mp4"},
                {"quality": "320kbps", "link": "https://aac.saavncdn.com/test_320.mp4"}
              ]
            }
        """.trimIndent()
        val obj = Json.parseToJsonElement(sampleJson).jsonObject
        val track = hq.parseSaavnSongObj(obj)!!
        assertEquals("Blinding Lights & Neon", track.title)
        assertEquals("The Weeknd", track.artist)
        assertEquals(200_000L, track.durationMs)

        val ranked320 = hq.rankStreamsByQuality(
            listOf(96 to "url96", 160 to "url160", 320 to "url320"),
            AudioQualityPref.HIGH,
        )
        assertEquals(320, ranked320.first().bitrateKbps)
        assertEquals("url320", ranked320.first().streamUrl)
    }
}
