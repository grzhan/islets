//go:build windows && amd64

package main

import (
	"context"
	"os"
	"os/exec"
	"path/filepath"
	"strconv"
	"strings"
	"syscall"
	"time"
	"unsafe"
)

var kernel = syscall.NewLazyDLL("kernel32.dll")
var user = syscall.NewLazyDLL("user32.dll")
var lastIdle, lastKernel, lastUser uint64

func sample() map[string]any {
	m := map[string]any{}
	var idle, k, u uint64
	ok, _, _ := kernel.NewProc("GetSystemTimes").Call(uintptr(unsafe.Pointer(&idle)), uintptr(unsafe.Pointer(&k)), uintptr(unsafe.Pointer(&u)))
	if ok != 0 {
		elapsed := k + u - lastKernel - lastUser
		if lastUser > 0 && elapsed > 0 && elapsed >= idle-lastIdle {
			m["cpu"] = float64(elapsed-(idle-lastIdle)) * 100 / float64(elapsed)
		}
		lastIdle, lastKernel, lastUser = idle, k, u
	}
	var mem struct {
		Length, Load                                                    uint32
		Total, Available, Page, PageAvail, Virtual, VirtAvail, Extended uint64
	}
	mem.Length = uint32(unsafe.Sizeof(mem))
	ok, _, _ = kernel.NewProc("GlobalMemoryStatusEx").Call(uintptr(unsafe.Pointer(&mem)))
	if ok != 0 {
		m["ram"] = mem.Total - mem.Available
		m["ramTotal"] = mem.Total
	}
	// Optional vendor telemetry. No driver or service installation.
	exe := filepath.Join(os.Getenv("SystemRoot"), "System32", "nvidia-smi.exe")
	if _, e := os.Stat(exe); e == nil {
		ctx, cancel := context.WithTimeout(context.Background(), 2200*time.Millisecond)
		defer cancel()
		cmd := exec.CommandContext(ctx, exe, "--query-gpu=utilization.gpu,memory.used,memory.total,temperature.gpu,fan.speed", "--format=csv,noheader,nounits")
		cmd.SysProcAttr = &syscall.SysProcAttr{HideWindow: true}
		if b, e := cmd.Output(); e == nil {
			values := strings.Split(strings.Split(string(b), "\n")[0], ",")
			if len(values) == 5 {
				for i, key := range []string{"gpu", "vram", "vramTotal", "temperature", "fan"} {
					if x, e := strconv.ParseFloat(strings.TrimSpace(values[i]), 64); e == nil {
						m[key] = x
					}
				}
			}
		}
	}
	return m
}

// No arbitrary commands, scripts, paths, text entry or key sequences from the peer.
var allowed = map[string][]uint16{
	"mute": {0xad}, "quieter": {0xae}, "louder": {0xaf}, "play": {0xb3}, "prev": {0xb1}, "next": {0xb0},
	"pageup": {0x21}, "pagedown": {0x22}, "snip": {0x5b, 0x10, 0x53}, "desktop": {0x5b, 0x44}, "switch": {0x12, 0x09},
}

func sendKey(name string) bool {
	keys, ok := allowed[name]
	if !ok {
		return false
	}
	// Win64 INPUT has an 8-byte header and a 32-byte union.
	type input struct {
		Kind, Pad          uint32
		VK, Scan           uint16
		Flags, Time, Align uint32
		Extra, Unused      uint64
	}
	pack := make([]input, 0, 2*len(keys))
	for _, k := range keys {
		pack = append(pack, input{Kind: 1, VK: k})
	}
	for i := len(keys) - 1; i >= 0; i-- {
		pack = append(pack, input{Kind: 1, VK: keys[i], Flags: 2})
	}
	n, _, _ := user.NewProc("SendInput").Call(uintptr(len(pack)), uintptr(unsafe.Pointer(&pack[0])), unsafe.Sizeof(pack[0]))
	return n == uintptr(len(pack))
}
