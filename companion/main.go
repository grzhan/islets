// Windows companion for the opt-in PC widgets. No persistent credentials or startup tasks.
package main

import (
	"crypto/ecdsa"
	"crypto/elliptic"
	"crypto/hmac"
	"crypto/rand"
	"crypto/sha256"
	"crypto/tls"
	"crypto/x509"
	"crypto/x509/pkix"
	_ "embed"
	"encoding/hex"
	"encoding/json"
	"errors"
	"flag"
	"fmt"
	"io"
	"log"
	"math/big"
	"net"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"strings"
	"sync"
	"time"
)

//go:embed panel.html
var panel string

const port = "39741"
const limit = 12 << 20

type transfer struct {
	Name string `json:"name"`
	Type string `json:"type"`
	Size int    `json:"size"`
	ID   string `json:"id"`
	data []byte
}
type bridge struct {
	sync.Mutex
	admin     string
	addr      string
	pin       string
	pending   string
	candidate string
	code      string
	expiry    time.Time
	token     string
	paired    string
	keys      bool
	lastKey   time.Time
	inbound   *transfer
	outbound  *transfer
	metrics   map[string]any
	tasks     taskReport
	send      func(string) bool
}

func random(n int) string {
	b := make([]byte, n)
	if _, err := rand.Read(b); err != nil {
		panic(err)
	}
	return hex.EncodeToString(b)
}
func certFor(ip net.IP) (tls.Certificate, string, error) {
	k, e := ecdsa.GenerateKey(elliptic.P256(), rand.Reader)
	if e != nil {
		return tls.Certificate{}, "", e
	}
	now := time.Now()
	opts := &x509.Certificate{SerialNumber: big.NewInt(now.UnixNano()), Subject: pkix.Name{CommonName: "Islets local companion"},
		NotBefore: now.Add(-24 * time.Hour), NotAfter: now.Add(30 * 24 * time.Hour), IPAddresses: []net.IP{ip},
		KeyUsage: x509.KeyUsageDigitalSignature, ExtKeyUsage: []x509.ExtKeyUsage{x509.ExtKeyUsageServerAuth}}
	der, e := x509.CreateCertificate(rand.Reader, opts, opts, k.Public(), k)
	if e != nil {
		return tls.Certificate{}, "", e
	}
	digest := sha256.Sum256(der)
	return tls.Certificate{Certificate: [][]byte{der}, PrivateKey: k}, hex.EncodeToString(digest[:10]), nil
}
func privateIP(chosen string) (net.IP, error) {
	if chosen != "" {
		ip := net.ParseIP(chosen)
		if ip.To4() != nil && ip.IsPrivate() {
			return ip.To4(), nil
		}
		return nil, errors.New("请指定本机局域网 IPv4 地址")
	}
	ifs, _ := net.Interfaces()
	for _, item := range ifs {
		if item.Flags&net.FlagUp == 0 || item.Flags&net.FlagLoopback != 0 {
			continue
		}
		a, _ := item.Addrs()
		for _, s := range a {
			ip, _, _ := net.ParseCIDR(s.String())
			if ip.To4() != nil && ip.IsPrivate() {
				return ip.To4(), nil
			}
		}
	}
	return nil, errors.New("未找到局域网地址，请连接局域网后重试")
}
func writeJSON(w http.ResponseWriter, x any) {
	w.Header().Set("Content-Type", "application/json")
	json.NewEncoder(w).Encode(x)
}
func reject(w http.ResponseWriter, code int) { http.Error(w, http.StatusText(code), code) }
func (b *bridge) reset() {
	b.token = ""
	b.pending = ""
	b.code = ""
	b.candidate = ""
	b.paired = ""
	b.inbound = nil
	b.outbound = nil
	b.keys = false
	b.tasks = taskReport{}
}
func (b *bridge) handler(admin bool) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Cache-Control", "no-store")
		w.Header().Set("X-Content-Type-Options", "nosniff")
		w.Header().Set("X-Frame-Options", "DENY")
		w.Header().Set("Referrer-Policy", "no-referrer")
		host, _, _ := net.SplitHostPort(r.RemoteAddr)
		ip := net.ParseIP(host)
		if admin {
			if !ip.IsLoopback() || !strings.HasPrefix(r.Host, "127.0.0.1:") {
				reject(w, 403)
				return
			}
			if r.URL.Path == "/" && r.Method == "GET" {
				w.Header().Set("Content-Type", "text/html; charset=utf-8")
				w.Header().Set("Content-Security-Policy", "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'")
				io.WriteString(w, panel)
				return
			}
		} else if !ip.IsPrivate() || r.TLS == nil {
			reject(w, 403)
			return
		}
		if r.Method != http.MethodPost {
			reject(w, 405)
			return
		}
		auth := r.Header.Get("Authorization")
		if !strings.HasPrefix(auth, "Bearer ") {
			reject(w, 401)
			return
		}
		key := strings.TrimPrefix(auth, "Bearer ")
		if len(key) != 64 {
			reject(w, 401)
			return
		}
		if _, err := hex.DecodeString(key); err != nil {
			reject(w, 401)
			return
		}
		b.Lock()
		defer b.Unlock()
		if time.Now().After(b.expiry) {
			b.pending = ""
			b.candidate = ""
			b.code = ""
		}
		if admin {
			if !hmac.Equal([]byte(key), []byte(b.admin)) {
				reject(w, 401)
				return
			}
		} else if r.URL.Path == "/disconnect" && b.token == "" && host == b.candidate && hmac.Equal([]byte(key), []byte(b.pending)) {
			b.reset()
			writeJSON(w, map[string]bool{"ok": true})
			return
		} else if r.URL.Path == "/pair" && b.token == "" {
			if b.pending != "" && (b.pending != key || b.candidate != host) {
				reject(w, 409)
				return
			}
			if b.pending == "" {
				b.pending = key
				b.candidate = host
				b.expiry = time.Now().Add(2 * time.Minute)
				ch, _ := rand.Int(rand.Reader, big.NewInt(1000000))
				b.code = fmt.Sprintf("%06d", ch.Int64())
			}
			writeJSON(w, map[string]any{"code": b.code})
			return
		} else if !hmac.Equal([]byte(key), []byte(b.token)) || b.paired != host {
			reject(w, 401)
			return
		}
		if admin {
			switch r.URL.Path {
			case "/local":
				writeJSON(w, map[string]any{"pair": b.addr + " " + b.pin, "pending": b.candidate, "code": b.code, "paired": b.paired, "keys": b.keys, "in": b.inbound, "out": b.outbound, "metrics": b.metrics, "tasks": b.tasks})
				return
			case "/tasks":
				b.tasks = taskReport{}
				if r.Header.Get("X-Enable") == "1" {
					b.tasks.Epoch = random(8)
				}
			case "/approve":
				if b.pending == "" || r.Header.Get("X-Code") != b.code {
					reject(w, 409)
					return
				}
				b.token = b.pending
				b.paired = b.candidate
				b.pending = ""
				b.code = ""
				b.candidate = ""
			case "/keys":
				b.keys = b.token != "" && r.Header.Get("X-Enable") == "1"
			case "/reject", "/disconnect":
				b.reset()
			case "/dismiss":
				b.inbound = nil
			case "/cancel":
				b.outbound = nil
			}
		} else {
			switch r.URL.Path {
			case "/tasks":
				reject(w, 403)
				return
			case "/disconnect":
				b.reset()
			case "/state":
				writeJSON(w, map[string]any{"keys": b.keys, "in": b.outbound, "out": b.inbound, "metrics": b.metrics, "tasks": b.tasks})
				return
			case "/key":
				if !b.keys || time.Since(b.lastKey) < 180*time.Millisecond {
					reject(w, 403)
					return
				}
				b.lastKey = time.Now()
				if !b.send(r.Header.Get("X-Key")) {
					reject(w, 400)
					return
				}
			}
		}
		if r.URL.Path == "/put" {
			if b.token == "" || (admin && b.outbound != nil) || (!admin && b.inbound != nil) {
				reject(w, 409)
				return
			}
			name := r.Header.Get("X-Filename")
			if len(name) < 1 || len(name) > 1000 {
				reject(w, 400)
				return
			}
			kind := "file"
			if r.Header.Get("X-Kind") == "text" {
				kind = "text"
			}
			// Reading the bounded body should never block the local dashboard or revocation.
			paired := b.token
			b.Unlock()
			data, err := io.ReadAll(http.MaxBytesReader(w, r.Body, limit))
			b.Lock()
			if err != nil || len(data) == 0 || (kind == "text" && len(data) > 64000) {
				reject(w, 413)
				return
			}
			if paired != b.token || (admin && b.outbound != nil) || (!admin && b.inbound != nil) {
				reject(w, 409)
				return
			}
			f := &transfer{Name: name, Type: kind, ID: random(12), Size: len(data), data: data}
			if admin {
				b.outbound = f
			} else {
				b.inbound = f
			}
		} else if r.URL.Path == "/fetch" || r.URL.Path == "/ack" {
			file := b.outbound
			if admin {
				file = b.inbound
			}
			if file == nil || file.ID != r.Header.Get("X-Item") {
				reject(w, 404)
				return
			}
			if r.URL.Path == "/fetch" {
				w.Header().Set("Content-Type", "application/octet-stream")
				w.Header().Set("Content-Disposition", "attachment")
				b.Unlock()
				defer b.Lock()
				w.Write(file.data)
				return
			}
			if admin {
				b.inbound = nil
			} else {
				b.outbound = nil
			}
		}
		writeJSON(w, map[string]bool{"ok": true})
	}
}
func server(h http.Handler) *http.Server {
	return &http.Server{Handler: h, ReadHeaderTimeout: 4 * time.Second, ReadTimeout: 45 * time.Second, WriteTimeout: 45 * time.Second, IdleTimeout: 20 * time.Second, MaxHeaderBytes: 8192}
}
func main() {
	addr := flag.String("ip", "", "局域网 IPv4 地址")
	noBrowser := flag.Bool("no-browser", false, "只输出控制台地址")
	flag.Parse()
	ip, err := privateIP(*addr)
	if err != nil {
		log.Fatal(err)
	}
	cert, pin, err := certFor(ip)
	if err != nil {
		log.Fatal(err)
	}
	b := &bridge{admin: random(32), addr: ip.String(), pin: pin, send: sendKey}
	tlsCfg := &tls.Config{Certificates: []tls.Certificate{cert}, MinVersion: tls.VersionTLS13}
	lan, err := tls.Listen("tcp4", net.JoinHostPort(ip.String(), port), tlsCfg)
	if err != nil {
		log.Fatal(err)
	}
	local, err := net.Listen("tcp4", "127.0.0.1:0")
	if err != nil {
		log.Fatal(err)
	}
	go func() { log.Fatal(server(b.handler(false)).Serve(lan)) }()
	go b.watchTasks()
	go func() {
		for {
			m := sample()
			b.Lock()
			b.metrics = m
			b.Unlock()
			time.Sleep(3 * time.Second)
		}
	}()
	url := "http://" + local.Addr().String() + "/#" + b.admin
	fmt.Println("浮岛互联   |   保留此窗口使用，关闭窗口即断开。")
	fmt.Println("本机控制台（勿转发）", url)
	if !*noBrowser {
		exec.Command(filepath.Join(os.Getenv("SystemRoot"), "System32", "rundll32.exe"), "url.dll,FileProtocolHandler", url).Start()
	}
	log.Fatal(server(b.handler(true)).Serve(local))
}
