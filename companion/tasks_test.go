package main

import (
	"database/sql"
	"encoding/json"
	"os"
	"path/filepath"
	"strings"
	"testing"
	"time"
)

func TestCodexTurns(t *testing.T) {
	root := t.TempDir()
	now := time.Date(2026, 12, 30, 12, 0, 0, 0, time.Local)
	event := func(kind string, at time.Time) string {
		return `{"timestamp":"` + at.Format(time.RFC3339Nano) + `","type":"event_msg","payload":{"type":"` + kind + `"}}` + "\n"
	}
	path := filepath.Join(root, "rollout-active.jsonl")
	appendLog := func(path, line string) {
		f, err := os.OpenFile(path, os.O_APPEND|os.O_CREATE|os.O_WRONLY, 0600)
		if err != nil {
			t.Fatal(err)
		}
		defer f.Close()
		if _, err = f.WriteString(line); err != nil {
			t.Fatal(err)
		}
	}
	appendLog(filepath.Join(root, "rollout-child.jsonl"), `{"type":"session_meta","payload":{"source":{"subagent":{}}}}`+"\n"+event("task_started", now))
	appendLog(filepath.Join(root, "rollout-old.jsonl"), event("task_complete", now.Add(-24*time.Hour)))
	appendLog(path, strings.Repeat("x", 600000)+"\n"+event("task_started", now.Add(-2*time.Hour))+event("token_count", now))
	monitor := taskMonitor{previous: make(map[string]taskSet)}
	row := taskRow{}
	check := func(run, done, alerts int) {
		t.Helper()
		next := map[string]logCursor{}
		states, err := monitor.logTasks("codex", root, next, now)
		if err != nil {
			t.Fatal(err)
		}
		monitor.cache = next
		row = monitor.count("codex", states, row, now)
		if row.Running != run || row.Done != done || row.Alerts != alerts {
			t.Fatalf("unexpected counts %+v", row)
		}
	}
	check(1, 0, 0)
	finish := event("task_complete", now)
	appendLog(path, finish[:20])
	check(1, 0, 0)
	appendLog(path, finish[20:])
	check(0, 1, 1)
	check(0, 1, 1)
	appendLog(path, event("task_started", now))
	check(1, 0, 1)
	appendLog(path, event("turn_aborted", now))
	check(0, 0, 1)
}

func TestAntigravityStatus(t *testing.T) {
	path := filepath.Join(t.TempDir(), "conversation_summaries.db")
	db, err := sql.Open("sqlite", path)
	if err != nil {
		t.Fatal(err)
	}
	defer db.Close()
	_, err = db.Exec(`CREATE TABLE conversation_summaries(conversation_id,status,last_modified_time,not_fully_idle,has_waiting_steps,non_top_level,nesting_depth,parent_conversation_id,killed,step_count);
 INSERT INTO conversation_summaries VALUES
 ('main','CASCADE_RUN_STATUS_RUNNING',datetime('now'),1,0,0,0,'',0,4),
 ('completed','CASCADE_RUN_STATUS_IDLE',datetime('now'),0,0,0,0,'',0,2),
 ('child','CASCADE_RUN_STATUS_IDLE',datetime('now'),0,0,1,1,'main',0,2),
 ('stopped','CASCADE_RUN_STATUS_IDLE',datetime('now'),0,0,0,0,'',1,2)`)
	if err != nil {
		t.Fatal(err)
	}
	m := taskMonitor{previous: map[string]taskSet{}}
	row := taskRow{}
	sample := func() taskRow {
		states, err := antigravityTasks(path)
		if err != nil {
			t.Fatal(err)
		}
		row = m.count("antigravity", states, row, time.Now())
		return row
	}
	if sample() != (taskRow{Running: 1, Done: 1}) {
		t.Fatal(row)
	}
	if _, err = db.Exec("UPDATE conversation_summaries SET status='CASCADE_RUN_STATUS_IDLE',not_fully_idle=0 WHERE conversation_id='main'"); err != nil {
		t.Fatal(err)
	}
	if sample() != (taskRow{Done: 2, Alerts: 1}) || sample().Alerts != 1 {
		t.Fatal(row)
	}
}

func TestLocalTaskSources(t *testing.T) {
	if os.Getenv("ISLETS_TEST_LOCAL") != "1" {
		t.Skip("opt-in local status check")
	}
	m := taskMonitor{}
	rows := m.scan(time.Now(), nil)
	for _, key := range []string{"codex", "antigravity"} {
		if rows[key].Issue == "error" || rows[key].Issue == "missing" {
			t.Errorf("%s unavailable", key)
		}
		data, _ := json.Marshal(rows[key])
		t.Logf("%s %s", key, data)
	}
}
