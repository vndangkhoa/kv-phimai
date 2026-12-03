package catalog

import (
	"os"
	"path/filepath"
	"strings"
	"testing"

	"phimai-backend/internal/kvtube"
)

func TestCuratedVietnameseAIChannelsValid(t *testing.T) {
	if len(curatedVietnameseAIChannels) < 50 {
		t.Fatalf("expected at least 50 curated channels, got %d", len(curatedVietnameseAIChannels))
	}
	seenUCs := make(map[string]string, len(curatedVietnameseAIChannels))
	for name, uc := range curatedVietnameseAIChannels {
		if strings.TrimSpace(name) == "" {
			t.Fatalf("curated channel has empty name for UC %q", uc)
		}
		if !strings.HasPrefix(uc, "UC") || len(uc) != 24 {
			t.Fatalf("channel %q has invalid YouTube channel ID %q", name, uc)
		}
		if prev, dup := seenUCs[uc]; dup {
			t.Fatalf("duplicate UC %q for %q and %q", uc, prev, name)
		}
		seenUCs[uc] = name
	}
}

func TestLoadAllMergesCuratedChannelsOnExistingVolume(t *testing.T) {
	tmpDir := t.TempDir()
	minimalMeta := `{"deadIds":[],"channelIds":{"Existing Channel":"UC0000000000000000000001"},"playlists":[]}`
	if err := os.WriteFile(filepath.Join(tmpDir, "meta-extra.json"), []byte(minimalMeta), 0644); err != nil {
		t.Fatalf("write meta-extra.json: %v", err)
	}
	if err := os.WriteFile(filepath.Join(tmpDir, "search-index.json"), []byte("[]"), 0644); err != nil {
		t.Fatalf("write search-index.json: %v", err)
	}

	cat := NewCatalog(tmpDir, "")
	if got := cat.ChannelIDs["Existing Channel"]; got != "UC0000000000000000000001" {
		t.Fatalf("existing channel overwritten or missing: got %q", got)
	}
	for name, uc := range curatedVietnameseAIChannels {
		if got := cat.ChannelIDs[name]; got != uc {
			t.Fatalf("expected curated channel %q -> %q after loadAll, got %q", name, uc, got)
		}
	}
}

func TestClassifyCrawledVideoVietnameseAIAndLongDuration(t *testing.T) {
	// 5h47m (20838s) AI tu tien film should be accepted (previously capped at 18000s)
	longFilm, ok := classifyCrawledVideo(kvtube.CrawledVideoItem{
		VideoID:       "abc123XYZ01",
		Title:         "Xuyên Không Thành Thiếu Gia Phế Vật Tu Tiên Giới",
		Channel:       "Ngụy Khi Sương Review1",
		LengthSeconds: 20838,
	}, "dai", true)
	if !ok {
		t.Fatalf("expected 5h47m film to be accepted up to 8h (28800s)")
	}
	if longFilm.Cat != "trung" {
		t.Fatalf("expected cat 'trung', got %q", longFilm.Cat)
	}

	// Below 60s and above 8h (28800s) should be rejected
	if _, ok := classifyCrawledVideo(kvtube.CrawledVideoItem{
		VideoID:       "shortVid001",
		Title:         "Phim AI ngắn",
		Channel:       "AI Phim",
		LengthSeconds: 45,
	}, "ngan", true); ok {
		t.Fatalf("expected <60s short to be rejected")
	}
	if _, ok := classifyCrawledVideo(kvtube.CrawledVideoItem{
		VideoID:       "tooLong0001",
		Title:         "Phim AI 9 giờ",
		Channel:       "Phim Cuốn AI",
		LengthSeconds: 32400,
	}, "dai", true); ok {
		t.Fatalf("expected >8h film to be rejected")
	}

	// Vietnamese history AI video -> cat vietnam, tool AI
	vnFilm, ok := classifyCrawledVideo(kvtube.CrawledVideoItem{
		VideoID:       "vnHist00001",
		Title:         "FULL - Khởi Nghĩa Lam Sơn | Việt Sử Ký AI",
		Channel:       "Việt Sử Ký AI",
		LengthSeconds: 2400,
	}, "dai", false)
	if !ok {
		t.Fatalf("expected Vietnamese history AI video to pass non-trusted classification")
	}
	if vnFilm.Cat != "vietnam" || vnFilm.Tool != "AI" {
		t.Fatalf("expected cat=vietnam tool=AI, got cat=%q tool=%q", vnFilm.Cat, vnFilm.Tool)
	}

	// Vietnamese short AI film should retain tool="AI" instead of "Short Drama"
	shortAIFilm, ok := classifyCrawledVideo(kvtube.CrawledVideoItem{
		VideoID:       "vnShortAI01",
		Title:         "[Phim AI] Quán Cơm Bà Mai Gắt - Phim ngắn AI Việt Nam",
		Channel:       "Chow AI Phim",
		LengthSeconds: 900,
	}, "ngan", false)
	if !ok {
		t.Fatalf("expected Vietnamese short AI film to pass")
	}
	if shortAIFilm.Tool != "AI" {
		t.Fatalf("expected tool 'AI', got %q", shortAIFilm.Tool)
	}

	// Blocked titles (Trailer, Members only) should be rejected
	for _, blockedTitle := range []string{"[Trailer] Phim AI 2026", "Phim AI Full (Members only)"} {
		if _, ok := classifyCrawledVideo(kvtube.CrawledVideoItem{
			VideoID:       "blocked0001",
			Title:         blockedTitle,
			Channel:       "Phim Cuốn AI",
			LengthSeconds: 1800,
		}, "dai", true); ok {
			t.Fatalf("expected blocked title %q to be rejected", blockedTitle)
		}
	}
}

func TestRealDataCatalogHasNewVietnameseAIChannels(t *testing.T) {
	dataDir := filepath.Join("..", "..", "data")
	cat := NewCatalog(dataDir, "")
	if len(cat.ChannelIDs) < 105 {
		t.Fatalf("expected at least 105 ChannelIDs in real data catalog, got %d", len(cat.ChannelIDs))
	}

	expectedChannels := []string{
		"Vũ Trụ Phim AI",
		"Phim Cuốn AI",
		"Việt Sử Ký AI",
		"AI Hoạ Sử Việt",
		"Ngụy Khi Sương Review1",
	}
	channels := cat.ListChannels("", "popular")
	dirMap := make(map[string]ChannelInfo, len(channels))
	for _, ch := range channels {
		dirMap[ch.Name] = ch
	}

	for _, name := range expectedChannels {
		uc := cat.ChannelIDs[name]
		if !strings.HasPrefix(uc, "UC") {
			t.Fatalf("expected ChannelIDs[%q] to have UC prefix, got %q", name, uc)
		}
		info, ok := dirMap[name]
		if !ok || info.Count == 0 {
			t.Fatalf("expected channel %q to appear in ListChannels with >=1 film", name)
		}
		if info.AuthorID != uc {
			t.Fatalf("expected ListChannels %q AuthorID=%q, got %q", name, uc, info.AuthorID)
		}
	}
}

func TestLoadAllMergesSeedCrawledFilmsOnExistingVolume(t *testing.T) {
	baseDir := t.TempDir()
	dataDir := filepath.Join(baseDir, "data")
	seedDir := filepath.Join(baseDir, "seed-data")
	if err := os.MkdirAll(dataDir, 0755); err != nil {
		t.Fatalf("mkdir dataDir: %v", err)
	}
	if err := os.MkdirAll(seedDir, 0755); err != nil {
		t.Fatalf("mkdir seedDir: %v", err)
	}
	if err := os.WriteFile(filepath.Join(dataDir, "search-index.json"), []byte("[]"), 0644); err != nil {
		t.Fatalf("write search-index.json: %v", err)
	}
	existingCrawled := `[{"id":"existVid001","rank":9800,"title":"Existing PVC Film","channel":"Existing Channel","views":"100","dur":"30 phút","cat":"dai","tool":"AI"}]`
	if err := os.WriteFile(filepath.Join(dataDir, "crawled-films.json"), []byte(existingCrawled), 0644); err != nil {
		t.Fatalf("write data crawled-films.json: %v", err)
	}
	seedCrawled := `[
		{"id":"existVid001","rank":9000,"title":"Older Duplicate From Seed","channel":"Existing Channel","views":"50","dur":"30 phút","cat":"dai","tool":"AI"},
		{"id":"newSeed0001","rank":9701,"title":"New Seeded AI Film 1","channel":"Vũ Trụ Phim AI","views":"500","dur":"45 phút","cat":"vietnam","tool":"AI"},
		{"id":"newSeed0002","rank":9702,"title":"New Seeded AI Film 2","channel":"Phim Cuốn AI","views":"600","dur":"1 giờ","cat":"dai","tool":"AI"}
	]`
	if err := os.WriteFile(filepath.Join(seedDir, "crawled-films.json"), []byte(seedCrawled), 0644); err != nil {
		t.Fatalf("write seed crawled-films.json: %v", err)
	}

	cat := NewCatalog(dataDir, "")
	if len(cat.Films) != 3 {
		t.Fatalf("expected 3 merged films, got %d", len(cat.Films))
	}
	existing, ok := cat.GetFilmByID("existVid001")
	if !ok || existing.Rank != 9800 || existing.Title != "Existing PVC Film" {
		t.Fatalf("existing PVC film should not be overwritten: %+v (ok=%v)", existing, ok)
	}
	s1, ok1 := cat.GetFilmByID("newSeed0001")
	s2, ok2 := cat.GetFilmByID("newSeed0002")
	if !ok1 || !ok2 {
		t.Fatalf("expected new seeded films to be merged: ok1=%v ok2=%v", ok1, ok2)
	}
	if s1.Rank != 9801 || s2.Rank != 9802 {
		t.Fatalf("expected fresh non-colliding ranks 9801 and 9802, got %d and %d", s1.Rank, s2.Rank)
	}
}
