package main

import (
	"bytes"
	"crypto/tls"
	"encoding/json"
	"net"
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestPairAndDrop(t *testing.T) {
	calls := 0
	b := &bridge{admin: random(32), addr: "192.168.2.1", send: func(s string) bool { calls++; return s == "mute" }}
	key := random(32)
	call := func(admin bool, k, path, data string, headers map[string]string, code int) *httptest.ResponseRecorder {
		r := httptest.NewRequest(http.MethodPost, "https://192.168.2.1/"+path, bytes.NewBufferString(data))
		r.RemoteAddr = "192.168.2.7:12345"
		if admin {
			r.RemoteAddr = "127.0.0.1:12345"
			r.Host = "127.0.0.1:7979"
		}
		r.TLS = &tls.ConnectionState{}
		r.Header.Set("Authorization", "Bearer "+k)
		for n, v := range headers {
			r.Header.Set(n, v)
		}
		w := httptest.NewRecorder()
		b.handler(admin)(w, r)
		if w.Code != code {
			t.Fatalf("%s got %d want %d", path, w.Code, code)
		}
		return w
	}
	call(false, key, "state", "", nil, 401)
	call(false, key, "pair", "", nil, 200)
	call(false, key, "state", "", nil, 401)
	call(false, key, "disconnect", "", nil, 200)
	if b.pending != "" || b.code != "" {
		t.Fatal("pending pair was not cancelled")
	}
	call(false, key, "pair", "", nil, 200)
	call(true, b.admin, "approve", "", map[string]string{"X-Code": "bad"}, 409)
	call(true, b.admin, "approve", "", map[string]string{"X-Code": b.code}, 200)
	call(false, key, "state", "", nil, 200)
	enable := map[string]string{"X-Enable": "1"}
	call(false, key, "tasks", "", enable, 403)
	if b.tasks.Epoch != "" {
		t.Fatal("headset enabled local monitoring")
	}
	call(true, b.admin, "tasks", "", enable, 200)
	if b.tasks.Epoch == "" {
		t.Fatal("monitor not enabled")
	}
	b.tasks.Rows = map[string]taskRow{"codex": {Running: 2, Done: 4}}
	if !bytes.Contains(call(false, key, "state", "", nil, 200).Body.Bytes(), []byte(`"codex":{"running":2,"done":4`)) {
		t.Fatal("missing task counts")
	}
	h := map[string]string{"X-Key": "mute"}
	call(false, key, "key", "", h, 403)
	if calls != 0 {
		t.Fatal("key sent before consent")
	}
	call(true, b.admin, "keys", "", map[string]string{"X-Enable": "1"}, 200)
	call(false, key, "key", "", h, 200)
	if calls != 1 {
		t.Fatal("key not delivered")
	}
	call(false, key, "put", "你好", map[string]string{"X-Filename": "test.txt", "X-Kind": "text"}, 200)
	call(false, key, "put", "again", nil, 409)
	read := map[string]string{"X-Item": b.inbound.ID}
	if call(true, b.admin, "fetch", "", read, 200).Body.String() != "你好" {
		t.Fatal("bad text")
	}
	call(true, b.admin, "ack", "", read, 200)
	call(true, b.admin, "put", "sample", map[string]string{"X-Filename": "test.bin"}, 200)
	h = map[string]string{"X-Item": b.outbound.ID}
	if call(false, key, "fetch", "", h, 200).Body.String() != "sample" {
		t.Fatal("bad file")
	}
	call(false, key, "ack", "", h, 200)
	call(true, b.admin, "disconnect", "", nil, 200)
	call(false, key, "state", "", nil, 401)
	if b.keys || b.token != "" || b.inbound != nil || b.outbound != nil || b.tasks.Epoch != "" || b.tasks.Rows != nil {
		t.Fatal("session leaked")
	}
}
func TestCert(t *testing.T) {
	c, pin, err := certFor(net.ParseIP("192.168.2.1"))
	if err != nil || len(c.Certificate) != 1 || len(pin) != 20 {
		t.Fatal("certificate")
	}
}
func TestWindowsStats(t *testing.T) {
	data := sample()
	if _, ok := data["ram"]; !ok {
		t.Fatal("memory unavailable")
	}
	out, _ := json.Marshal(data)
	t.Log(string(out))
}
