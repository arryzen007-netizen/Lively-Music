// Copyright (c) 2026 ryzen. All rights reserved.
// App created by ryzen.

import Foundation

enum GenreEngine {
    static let rules: [(String, [String])] = [
        ("Haryanvi", ["haryanvi", "masoom sharma", "dhanda nyoliwala", "khasa aala", "sumit goswami", "raju punjabi", "pranjal dahiya", "mc square"]),
        ("Punjabi", ["punjabi", "karan aujla", "diljit", "sidhu", "moose wala", "shubh", "ap dhillon", "arjan dhillon", "guru randhawa"]),
        ("Lo-Fi & Chill", ["lofi", "lo-fi", "chill", "ambient", "slowed", "reverb", "instrumental"]),
        ("Electronic", ["electronic", "edm", "synthwave", "techno", "house", "trance", "dubstep", "remix"]),
        ("Hip-Hop & Rap", ["hip-hop", "hip hop", "rap", "trap", "drill", "seedhe maut", "divine", "krsna", "raftaar"]),
        ("Devotional", ["bhajan", "aarti", "chalisa", "mantra", "devotional", "kirtan"]),
        ("Rock & Metal", ["rock", "metal", "punk", "grunge", "alternative"]),
        ("Bollywood", ["bollywood", "hindi", "arijit", "pritam", "shreya ghoshal", "jubin", "atif aslam"]),
        ("Pop", ["pop", "weeknd", "taylor swift", "billie eilish", "dua lipa", "ed sheeran", "bruno mars"]),
    ]

    static let vibeRules: [(String, [String])] = [
        ("Sad", ["sad", "heartbreak", "bewafa", "dard", "alone", "broken", "yaad", "tanha"]),
        ("Romantic", ["romantic", "love", "pyar", "ishq", "dil", "mohabbat", "crush"]),
        ("Party", ["party", "dj", "dance", "club", "bhangra", "banger", "wedding"]),
        ("Attitude", ["badmashi", "gangster", "attitude", "jaat", "mafia", "swag", "boss", "drill"]),
        ("Workout", ["gym", "workout", "beast", "power", "motivation", "phonk"]),
        ("Chill", ["lofi", "lo-fi", "chill", "slowed", "reverb", "midnight", "soft", "calm"]),
    ]

    static func inferGenre(for track: Track) -> String {
        let hay = "\(track.album) \(track.artist) \(track.title)".lowercased()
        return rules.first { _, kws in kws.contains { hay.contains($0) } }?.0 ?? "Pop"
    }

    static func inferVibe(for track: Track) -> String? {
        let hay = "\(track.album) \(track.title)".lowercased()
        return vibeRules.first { _, kws in kws.contains { hay.contains($0) } }?.0
    }

    static func normalize(_ raw: String) -> String {
        raw.replacingOccurrences(of: "\\s*[\\[(].*?[\\])]", with: "", options: .regularExpression)
            .lowercased()
            .replacingOccurrences(of: "[^a-z0-9 ]", with: " ", options: .regularExpression)
            .split(separator: " ")
            .joined(separator: " ")
    }

    static func isDuplicateTitle(_ a: String, _ b: String) -> Bool {
        let na = normalize(a), nb = normalize(b)
        if na.count >= 3 && (na == nb || na.contains(nb) || nb.contains(na)) { return true }
        let ta = Set(na.split(separator: " ").filter { $0.count >= 3 })
        let tb = Set(nb.split(separator: " ").filter { $0.count >= 3 })
        if ta.isEmpty || tb.isEmpty { return false }
        let overlap = Double(ta.intersection(tb).count) / Double(ta.union(tb).count)
        return overlap >= 0.55
    }

    static func isStrictLyricsMatch(title: String, artist: String, candTitle: String, candArtist: String, targetSec: Int, candSec: Int, toleranceSec: Int) -> Bool {
        let nt = normalize(title), ct = normalize(candTitle)
        if nt.isEmpty || ct.isEmpty { return false }
        let titleOk = (nt == ct) || nt.contains(ct) || ct.contains(nt)
        let titleTokens = Set(nt.split(separator: " ").filter { $0.count >= 2 })
        let candTokens = Set(ct.split(separator: " ").filter { $0.count >= 2 })
        let overlap = titleTokens.isEmpty || candTokens.isEmpty ? 0.0 :
            Double(titleTokens.intersection(candTokens).count) / Double(titleTokens.union(candTokens).count)
        guard titleOk || overlap >= 0.6 else { return false }
        if targetSec > 0 && candSec > 0 && abs(targetSec - candSec) > max(toleranceSec, 10) {
            return false
        }
        let na = normalize(artist), ca = normalize(candArtist)
        if !na.isEmpty && !ca.isEmpty {
            let primary = na.split(separator: " ").first.map(String.init) ?? ""
            if primary.count >= 3 && !(ca.contains(primary) || na.contains(ca)) {
                return overlap >= 0.85
            }
        }
        return true
    }
}

final class MusicAPIService {
    private let session: URLSession = {
        let cfg = URLSessionConfiguration.default
        cfg.timeoutIntervalForRequest = 12
        cfg.timeoutIntervalForResource = 20
        return URLSession(configuration: cfg)
    }()

    func searchTracks(query: String, prefs: PlayerPreferences) async -> [Track] {
        let clean = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return [] }
        var results: [Track] = []
        if prefs.enablePrimaryCatalog {
            results.append(contentsOf: await searchPrimaryCatalog(query: clean, quality: prefs.qualityPref))
        }
        if prefs.enableElectronicMirror {
            results.append(contentsOf: await searchElectronicMirror(query: clean))
        }
        var seen = Set<String>()
        return results.filter { seen.insert($0.id).inserted }
    }

    func recommendByGenreAndVibe(seed: Track, excludeIds: Set<String>, prefs: PlayerPreferences) async -> [Track] {
        let genre = GenreEngine.inferGenre(for: seed)
        let vibe = GenreEngine.inferVibe(for: seed)
        var queries: [String] = []
        if let vibe { queries.append("\(genre) \(vibe) songs") }
        queries.append("latest \(genre) hits")
        queries.append("top \(genre) songs")

        var collected: [Track] = []
        for q in queries {
            let batch = await searchTracks(query: q, prefs: prefs)
            collected.append(contentsOf: batch)
        }
        var seen = Set<String>()
        return collected
            .filter { cand in
                guard cand.id != seed.id, !excludeIds.contains(cand.id) else { return false }
                guard !GenreEngine.isDuplicateTitle(seed.title, cand.title) else { return false }
                return seen.insert(cand.id).inserted
            }
            .shuffled()
            .prefix(20)
            .map { $0 }
    }

    func recommendByGenre(_ genre: String, excludeIds: Set<String>, prefs: PlayerPreferences) async -> [Track] {
        let batch = await searchTracks(query: "top \(genre) hits", prefs: prefs)
        var seen = Set<String>()
        return batch
            .filter { !excludeIds.contains($0.id) && seen.insert($0.id).inserted }
            .prefix(16)
            .map { $0 }
    }

    func fetchLyrics(for track: Track, prefs: PlayerPreferences) async -> LyricsResult? {
        let cleanTitle = track.title.replacingOccurrences(of: "\\s*[\\[(].*?[\\])]", with: "", options: .regularExpression)
        let cleanArtist = track.artist.components(separatedBy: ",").first?.trimmingCharacters(in: .whitespaces) ?? track.artist
        let targetSec = Int(track.durationMs / 1000)
        if let primary = await fetchSyncedDB(title: cleanTitle, artist: cleanArtist, targetSec: targetSec, toleranceSec: prefs.matchToleranceSec) {
            return primary
        }
        if prefs.enableLyricsFallback {
            return await fetchPublicMirror(title: cleanTitle, artist: cleanArtist)
        }
        return nil
    }

    func pingSources(prefs: PlayerPreferences) async -> [SourceTestResult] {
        async let r1 = pingEndpoint(id: "primary", name: "Primary 320 kbps Catalog", urlString: "https://saavn.sumit.co/api/search/songs?query=pop&limit=1")
        async let r2 = pingEndpoint(id: "electronic", name: "Electronic & Indie Mirror", urlString: "https://discoveryprovider.audius.co/v1/tracks/search?query=electronic&app_name=LivelyMusic")
        async let r3 = pingEndpoint(id: "lyrics", name: "Synced Lyrics Database", urlString: "https://lrclib.net/api/search?q=lofi")
        return await [r1, r2, r3]
    }

    private func pingEndpoint(id: String, name: String, urlString: String) async -> SourceTestResult {
        guard let url = URL(string: urlString) else {
            return SourceTestResult(id: id, name: name, ok: false, latencyMs: 0, detail: "Invalid URL")
        }
        let start = Date()
        do {
            var req = URLRequest(url: url)
            req.setValue("LivelyMusic/2.2.0 (ryzen)", forHTTPHeaderField: "User-Agent")
            let (_, resp) = try await session.data(for: req)
            let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
            let ms = Int(Date().timeIntervalSince(start) * 1000)
            return SourceTestResult(id: id, name: name, ok: (200...299).contains(code), latencyMs: ms, detail: "HTTP \(code)")
        } catch {
            let ms = Int(Date().timeIntervalSince(start) * 1000)
            return SourceTestResult(id: id, name: name, ok: false, latencyMs: ms, detail: "Unreachable")
        }
    }

    func checkLatestUpdate() async -> UpdateInfo? {
        guard let url = URL(string: "https://api.github.com/repos/arryzen007-netizen/Lively-Music/releases/latest") else { return nil }
        var req = URLRequest(url: url)
        req.setValue("LivelyMusic/2.2.0 (ryzen)", forHTTPHeaderField: "User-Agent")
        guard let (data, resp) = try? await session.data(for: req),
              (resp as? HTTPURLResponse)?.statusCode == 200,
              let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let tag = json["tag_name"] as? String else { return nil }
        let version = tag.trimmingCharacters(in: CharacterSet(charactersIn: "vV"))
        return UpdateInfo(
            version: version,
            title: (json["name"] as? String) ?? tag,
            releaseNotes: (json["body"] as? String) ?? "",
            htmlUrl: (json["html_url"] as? String) ?? ""
        )
    }

    private func pickStreamUrl(from downloads: [[String: Any]], quality: AudioQualityPref) -> String {
        let wanted = quality.targetBitrate
        let scored: [(Int, String)] = downloads.compactMap { entry in
            let url = (entry["url"] as? String) ?? (entry["link"] as? String) ?? ""
            guard !url.isEmpty else { return nil }
            let qStr = (entry["quality"] as? String) ?? ""
            let digits = qStr.components(separatedBy: CharacterSet.decimalDigits.inverted).joined()
            let kbps = Int(digits) ?? 0
            return (kbps, url)
        }
        guard !scored.isEmpty else { return "" }
        if let exact = scored.first(where: { $0.0 == wanted }) { return exact.1 }
        if let below = scored.filter({ $0.0 <= wanted }).max(by: { $0.0 < $1.0 }) { return below.1 }
        return scored.max(by: { $0.0 < $1.0 })?.1 ?? scored[0].1
    }

    private func searchPrimaryCatalog(query: String, quality: AudioQualityPref) async -> [Track] {
        guard let encoded = query.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
              let url = URL(string: "https://saavn.sumit.co/api/search/songs?query=\(encoded)&limit=15") else { return [] }
        guard let (data, resp) = try? await session.data(from: url),
              (resp as? HTTPURLResponse)?.statusCode == 200,
              let root = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let dataObj = root["data"] as? [String: Any],
              let results = dataObj["results"] as? [[String: Any]] else { return [] }
        return results.compactMap { item in
            guard let id = item["id"] as? String,
                  let name = item["name"] as? String else { return nil }
            let dur = Int64("\(item["duration"] ?? 0)") ?? 0
            let downloads = item["downloadUrl"] as? [[String: Any]] ?? []
            let bestStream = pickStreamUrl(from: downloads, quality: quality)
            guard !bestStream.isEmpty else { return nil }
            let images = item["image"] as? [[String: Any]] ?? []
            let art = images.last?["url"] as? String ?? images.last?["link"] as? String ?? ""
            let artistsObj = item["artists"] as? [String: Any]
            let primaryArr = artistsObj?["primary"] as? [[String: Any]] ?? []
            let artistName = primaryArr.compactMap { ($0["name"] as? String).map(decodeHtmlEntities) }.prefix(2).joined(separator: ", ")
            let albumName = ((item["album"] as? [String: Any])?["name"] as? String).map(decodeHtmlEntities) ?? ""
            return Track(
                id: "hq:\(id)",
                title: decodeHtmlEntities(name),
                artist: artistName.isEmpty ? "Unknown Artist" : artistName,
                album: albumName,
                durationMs: dur * 1000,
                artworkUrl: art,
                streamUrl: bestStream,
                source: .online,
                sourceTag: "Primary \(quality.shortBadge)"
            )
        }
    }

    private func searchElectronicMirror(query: String) async -> [Track] {
        guard let encoded = query.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
              let url = URL(string: "https://discoveryprovider.audius.co/v1/tracks/search?query=\(encoded)&app_name=LivelyMusic") else { return [] }
        guard let (data, resp) = try? await session.data(from: url),
              (resp as? HTTPURLResponse)?.statusCode == 200,
              let root = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let arr = root["data"] as? [[String: Any]] else { return [] }
        return arr.prefix(8).compactMap { item in
            guard let id = item["id"] as? String,
                  let title = item["title"] as? String else { return nil }
            let user = (item["user"] as? [String: Any])?["name"] as? String ?? "Independent Artist"
            let dur = Int64("\(item["duration"] ?? 0)") ?? 0
            let artObj = item["artwork"] as? [String: Any]
            let art = artObj?["480x480"] as? String ?? artObj?["150x150"] as? String ?? ""
            return Track(
                id: "aud:\(id)",
                title: decodeHtmlEntities(title),
                artist: decodeHtmlEntities(user),
                album: (item["genre"] as? String) ?? "Electronic",
                durationMs: dur * 1000,
                artworkUrl: art,
                streamUrl: "https://discoveryprovider.audius.co/v1/tracks/\(id)/stream?app_name=LivelyMusic",
                source: .online,
                sourceTag: "Indie Mirror"
            )
        }
    }

    private func fetchSyncedDB(title: String, artist: String, targetSec: Int, toleranceSec: Int) async -> LyricsResult? {
        guard let qt = "\(title) \(artist)".addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
              let url = URL(string: "https://lrclib.net/api/search?q=\(qt)") else { return nil }
        var req = URLRequest(url: url)
        req.setValue("LivelyMusic/2.2.0 (ryzen)", forHTTPHeaderField: "User-Agent")
        guard let (data, resp) = try? await session.data(for: req),
              (resp as? HTTPURLResponse)?.statusCode == 200,
              let arr = try? JSONSerialization.jsonObject(with: data) as? [[String: Any]] else { return nil }

        let matched = arr.first { item in
            let ct = (item["trackName"] as? String) ?? ""
            let ca = (item["artistName"] as? String) ?? ""
            let cd = Int((item["duration"] as? Double) ?? 0)
            return GenreEngine.isStrictLyricsMatch(title: title, artist: artist, candTitle: ct, candArtist: ca, targetSec: targetSec, candSec: cd, toleranceSec: toleranceSec)
        }
        guard let item = matched else { return nil }
        let syncedRaw = item["syncedLyrics"] as? String ?? ""
        let plain = item["plainLyrics"] as? String
        let lines = parseLrc(syncedRaw)
        if lines.isEmpty && (plain?.isEmpty ?? true) { return nil }
        return LyricsResult(syncedLines: lines, plainLyrics: plain)
    }

    private func fetchPublicMirror(title: String, artist: String) async -> LyricsResult? {
        guard let ea = artist.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed),
              let et = title.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed),
              let url = URL(string: "https://api.lyrics.ovh/v1/\(ea)/\(et)") else { return nil }
        var req = URLRequest(url: url)
        req.setValue("LivelyMusic/2.2.0 (ryzen)", forHTTPHeaderField: "User-Agent")
        guard let (data, resp) = try? await session.data(for: req),
              (resp as? HTTPURLResponse)?.statusCode == 200,
              let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let text = obj["lyrics"] as? String, !text.isEmpty else { return nil }
        return LyricsResult(syncedLines: [], plainLyrics: text)
    }

    private func parseLrc(_ raw: String) -> [LyricsLine] {
        guard !raw.isEmpty else { return [] }
        let regex = try? NSRegularExpression(pattern: "\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?](.*)")
        var out: [LyricsLine] = []
        for line in raw.components(separatedBy: .newlines) {
            let ns = line.trimmingCharacters(in: .whitespaces) as NSString
            guard let m = regex?.firstMatch(in: line, range: NSRange(location: 0, length: ns.length)),
                  let min = Int64(ns.substring(with: m.range(at: 1))),
                  let sec = Int64(ns.substring(with: m.range(at: 2))) else { continue }
            let frac = m.range(at: 3).location != NSNotFound ? ns.substring(with: m.range(at: 3)) : "0"
            let msPart = Int64(frac.prefix(3).padding(toLength: 3, withPad: "0", startingAt: 0)) ?? 0
            let text = ns.substring(with: m.range(at: 4)).trimmingCharacters(in: .whitespaces)
            if !text.isEmpty {
                out.append(LyricsLine(timeMs: min * 60_000 + sec * 1_000 + msPart, text: text))
            }
        }
        return out.sorted { $0.timeMs < $1.timeMs }
    }
}
