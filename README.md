# JARVIS Frame

An open-source AI-glasses platform: Android phone app, BLE wearable firmware,
and 3D-printed frame — all local-first, no cloud required.

## Components

**Android App** (`android-app/`)
A multi-module Kotlin/Compose application that acts as the brain of the system.
It handles speech-to-text, memory storage (Room), camera capture, and drives the
glasses HUD over BLE. The app is structured as MVI-lite MVVM with Hilt DI, and
every core capability is fronted by a repository interface with real and fake
implementations so the entire UI can be developed without hardware.

**Firmware** (`firmware/`)
BLE peripheral firmware for the glasses module, targeting the nRF52840 (Seeed
XIAO BLE Sense). Receives HUD cards and recording-state commands from the phone,
sends button events, battery status, and heartbeats back. The wire protocol is
documented in the BLE protocol spec. Not yet started.

**CAD / Frame** (`cad/`)
OpenSCAD parametric model of the glasses frame ("mule v2"). Designed for FDM
printing, holds the XIAO module, OLED display, and battery. Includes a bill of
materials and hardware assembly notes.

## Documentation

- [Architecture](docs/ARCHITECTURE.md) — system design, module map, threading model
- [BLE Protocol](docs/BLE_PROTOCOL.md) — wire format, message types, connection lifecycle
- [Data Model](docs/DATA_MODEL.md) — Room schema and entity relationships

## Status

**Phase 1 complete. Phase 2 in progress.**

See [BUILD_PLAN.md](BUILD_PLAN.md) for Week 1 concrete tasks.
