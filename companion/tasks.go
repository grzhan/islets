package main

import (
	"bufio"
	"bytes"
	"database/sql"
	"encoding/json"
	"io"
	"io/fs"
	"net/url"
	"os"
	"path/filepath"
	"regexp"
	"strconv"
	"strings"
	"time"

	"github.com/klauspost/compress/zstd"
	_ "modernc.org/sqlite"
)

// Only these two types cross the pairing boundary. Paths and session IDs stay local.
type taskReport struct {
	Epoch string             `json:"epoch"`
	Rows  map[string]taskRow `json:"rows,omitempty"`
}
type taskRow struct {
	Running int    `json:"running"`
	Done    int    `json:"done"`
	Alerts  int    `json:"alerts"`
	Issue   string `json:"issue,omitempty"`
}

type taskState struct {
	status string
	at     time.Time
}
type taskSet map[string]taskState
type logCursor struct {
	taskState
	modified     time.Time
	size, offset int64
	child        bool
}
type taskMonitor struct {
	cache    map[string]logCursor
	previous map[string]taskSet
}

func (b *bridge) watchTasks() {
	var monitor taskMonitor
	var epoch string
	for {
		b.Lock()
		report := b.tasks
		b.Unlock()
		if report.Epoch != epoch {
			monitor = taskMonitor{}
			epoch = report.Epoch
		}
		if epoch != "" {
			report.Rows = monitor.scan(time.Now(), report.Rows)
			b.Lock()
			if b.tasks.Epoch == epoch {
				b.tasks = report
			}
			b.Unlock()
		}
		time.Sleep(3 * time.Second)
	}
}

func (m *taskMonitor) scan(now time.Time, last map[string]taskRow) map[string]taskRow {
	home, _ := os.UserHomeDir()
	root := func(env, name string) string {
		if path := os.Getenv(env); path != "" {
			return path
		}
		return filepath.Join(home, name)
	}
	if m.previous == nil {
		m.previous = make(map[string]taskSet)
	}
	rows := make(map[string]taskRow)
	next := make(map[string]logCursor)
	for source, path := range map[string]string{
		"codex":       filepath.Join(root("CODEX_HOME", ".codex"), "sessions"),
		"claude":      filepath.Join(root("CLAUDE_CONFIG_DIR", ".claude"), "projects"),
		"dsh":         filepath.Join(root("DSH_HOME", ".dsh"), "sessions"),
		"antigravity": filepath.Join(home, ".gemini", "antigravity", "conversation_summaries.db"),
	} {
		var states taskSet
		var err error
		if source == "antigravity" {
			states, err = antigravityTasks(path)
		} else {
			states, err = m.logTasks(source, path, next, now)
		}
		row := taskRow{Alerts: last[source].Alerts}
		if err != nil {
			row.Issue = "error"
			if os.IsNotExist(err) {
				row.Issue = "missing"
			}
		} else {
			row = m.count(source, states, last[source], now)
		}
		rows[source] = row
	}
	m.cache = next
	return rows
}

func (m *taskMonitor) count(source string, states taskSet, last taskRow, now time.Time) taskRow {
	row := taskRow{Alerts: last.Alerts}
	y, month, day := now.Date()
	midnight := time.Date(y, month, day, 0, 0, 0, 0, now.Location())
	for id, s := range states {
		switch s.status {
		case "running":
			if now.Sub(s.at) < time.Hour {
				row.Running++
			} else if !s.at.Before(midnight) {
				row.Issue = "stale"
			}
		case "done":
			if s.at.Before(midnight) {
				continue
			}
			row.Done++
			prev := m.previous[source]
			// A new turn may start and finish between two polls. Idle summary updates
			// alone are not evidence of a new Antigravity turn.
			before := prev[id]
			if prev != nil && now.Sub(s.at) < time.Minute && (before.status != "done" || source == "codex" && s.at.After(before.at)) {
				row.Alerts++
			}
		}
	}
	m.previous[source] = states
	return row
}

func antigravityTasks(path string) (taskSet, error) {
	if _, err := os.Stat(path); err != nil {
		return nil, err
	}
	u := url.URL{Scheme: "file", Path: "/" + filepath.ToSlash(path), RawQuery: "mode=ro"}
	db, err := sql.Open("sqlite", u.String())
	if err != nil {
		return nil, err
	}
	defer db.Close()
	rows, err := db.Query(`SELECT conversation_id,status,unixepoch(last_modified_time),not_fully_idle,has_waiting_steps
 FROM conversation_summaries WHERE coalesce(non_top_level,0)=0 AND coalesce(nesting_depth,0)=0
 AND coalesce(parent_conversation_id,'')='' AND coalesce(killed,0)=0 AND step_count>0
 AND unixepoch(last_modified_time)>=unixepoch('now','-1 day')`)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	result := make(taskSet)
	for rows.Next() {
		var id, status string
		var ts int64
		var busy, waiting bool
		if err := rows.Scan(&id, &status, &ts, &busy, &waiting); err != nil {
			return nil, err
		}
		switch {
		case status == "CASCADE_RUN_STATUS_RUNNING" || busy || waiting:
			result[id] = taskState{"running", time.Unix(ts, 0)}
		case status == "CASCADE_RUN_STATUS_IDLE":
			result[id] = taskState{"done", time.Unix(ts, 0)}
		}
	}
	return result, rows.Err()
}

var dshLog = regexp.MustCompile(`^session(?:\.v([0-9]+))?\.jsonl(?:\.zstd)?$`)

func (m *taskMonitor) logTasks(source, root string, next map[string]logCursor, now time.Time) (taskSet, error) {
	result := make(taskSet)
	versions := map[string]int{}
	err := filepath.WalkDir(root, func(path string, d fs.DirEntry, err error) error {
		if err != nil {
			return err
		}
		if d.IsDir() {
			if d.Name() == "subagents" {
				return fs.SkipDir
			}
			return nil
		}
		if !d.Type().IsRegular() {
			return nil
		}
		name, id := d.Name(), path
		switch source {
		case "dsh":
			parts := dshLog.FindStringSubmatch(name)
			if parts == nil {
				return nil
			}
			id = filepath.Dir(path)
			version, _ := strconv.Atoi(parts[1])
			if old, ok := versions[id]; ok && old >= version {
				return nil
			}
			versions[id] = version
			delete(result, id)
		case "claude":
			if !strings.HasSuffix(name, ".jsonl") || filepath.Dir(filepath.Dir(path)) != root {
				return nil
			}
		case "codex":
			if !strings.HasPrefix(name, "rollout-") || !strings.HasSuffix(name, ".jsonl") {
				return nil
			}
		}
		info, err := d.Info()
		if err != nil {
			return err
		}
		cur := m.cache[path]
		if info.Size() != cur.size || !info.ModTime().Equal(cur.modified) {
			if info.Size() <= cur.size {
				cur = logCursor{}
			}
			// Windows can retain an old modification time until the writer closes.
			// Read Codex event timestamps even when the rollout directory is old.
			if source == "codex" || now.Sub(info.ModTime()) < 25*time.Hour || cur.size > 0 {
				if source == "codex" && cur.offset == 0 && info.Size() > 256<<10 {
					if err := cur.seekTurn(path, info.Size(), now); err != nil {
						return err
					}
				}
				if err := cur.read(source, path, info); err != nil {
					return err
				}
			}
			cur.size, cur.modified = info.Size(), info.ModTime()
		}
		next[path] = cur
		if !cur.child && cur.status != "" {
			result[id] = cur.taskState
		}
		return nil
	})
	return result, err
}

// A resumed desktop thread can have hundreds of MB of old tool output.
// Find a recent turn boundary from the end before switching to incremental reads.
func (c *logCursor) seekTurn(path string, size int64, now time.Time) error {
	f, err := os.Open(path)
	if err != nil {
		return err
	}
	defer f.Close()
	buf := make([]byte, 256<<10)
	if _, err := f.ReadAt(buf, 0); err != nil {
		return err
	}
	if end := bytes.IndexByte(buf, '\n'); end >= 0 {
		c.event("codex", buf[:end], now)
		if c.child {
			return nil
		}
	}
	for end := size; end > int64(len(buf)); {
		start := end - int64(len(buf))
		if _, err := f.ReadAt(buf, start); err != nil {
			return err
		}
		i := bytes.IndexByte(buf, '\n') + 1
		for _, line := range bytes.Split(buf[i:], []byte{'\n'}) {
			if !bytes.Contains(line, []byte("event_msg")) {
				continue
			}
			var ev struct {
				Timestamp, Type string
				Payload         struct{ Type string }
			}
			if json.Unmarshal(line, &ev) != nil || ev.Type != "event_msg" {
				continue
			}
			at, _ := time.Parse(time.RFC3339Nano, ev.Timestamp)
			if now.Sub(at) > 25*time.Hour || ev.Payload.Type == "task_started" || ev.Payload.Type == "task_complete" || ev.Payload.Type == "turn_aborted" {
				c.offset = start + int64(i)
				return nil
			}
		}
		// Overlap blocks so an event split between reads is visible in full.
		end = start + int64(len(buf))/2
	}
	return nil
}

// Advance only over complete records. Very large tool outputs are skipped without
// keeping a copy of the conversation or blocking future records.
func (c *logCursor) read(source, path string, info fs.FileInfo) error {
	if c.child {
		return nil
	}
	f, err := os.Open(path)
	if err != nil {
		return err
	}
	defer f.Close()
	var r io.Reader = io.NewSectionReader(f, c.offset, info.Size()-c.offset)
	compressed := strings.HasSuffix(path, ".zstd")
	if compressed {
		decoder, err := zstd.NewReader(r, zstd.WithDecoderConcurrency(1), zstd.WithDecoderMaxMemory(128<<20))
		if err != nil {
			return err
		}
		defer decoder.Close()
		r = decoder
	}
	reader := bufio.NewReaderSize(r, 128<<10)
	var consumed int64
	for {
		line, err := reader.ReadSlice('\n')
		consumed += int64(len(line))
		large := err == bufio.ErrBufferFull
		for err == bufio.ErrBufferFull {
			line, err = reader.ReadSlice('\n')
			consumed += int64(len(line))
		}
		if err == io.EOF {
			break
		}
		if err != nil {
			return err
		}
		if !large {
			c.event(source, line, info.ModTime())
		}
		if !compressed {
			c.offset += consumed
		}
		consumed = 0
		if c.child {
			break
		}
	}
	if compressed {
		c.offset = info.Size()
	}
	return nil
}

func (c *logCursor) event(source string, line []byte, modified time.Time) {
	if source == "codex" && !bytes.Contains(line, []byte("event_msg")) && !bytes.Contains(line, []byte("session_meta")) {
		return
	}
	var ev struct {
		Type, Timestamp string
		Payload         struct {
			Type   string
			Source json.RawMessage
		}
		Data    struct{ Reason struct{ Kind string } }
		Message struct {
			Stop string `json:"stop_reason"`
		}
		IsSidechain, IsMeta bool
		DelegationDepth     int
	}
	if json.Unmarshal(line, &ev) != nil {
		return
	}
	at, err := time.Parse(time.RFC3339Nano, ev.Timestamp)
	if err != nil {
		at = modified
	}
	switch source {
	case "codex":
		if ev.Type == "session_meta" {
			c.child = bytes.Contains(ev.Payload.Source, []byte("subagent"))
			return
		}
		if ev.Type != "event_msg" {
			return
		}
		switch ev.Payload.Type {
		case "task_started":
			c.status = "running"
		case "task_complete":
			c.status = "done"
		case "turn_aborted", "task_failed":
			c.status = ""
		default:
			if c.status != "running" {
				return
			}
		}
	case "claude":
		if ev.IsSidechain || ev.IsMeta {
			return
		}
		switch ev.Type {
		case "user":
			c.status = "running"
		case "assistant":
			switch ev.Message.Stop {
			case "end_turn", "stop_sequence":
				c.status = "done"
			case "tool_use", "":
				c.status = "running"
			default:
				c.status = ""
			}
		default:
			return
		}
	case "dsh":
		switch ev.Type {
		case "session":
			c.child = ev.DelegationDepth > 0
			return
		case "turn/start", "step/start", "tool/result":
			c.status = "running"
		case "turn/end":
			c.status = ""
			if ev.Data.Reason.Kind == "completed" {
				c.status = "done"
			}
		default:
			return
		}
	}
	c.at = at
}
