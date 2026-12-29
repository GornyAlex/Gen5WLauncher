# Sonata Hybrid • RadioArt HEV B5.14

B5.14 merges [Gen5WLauncher v0.6.8](https://github.com/DVWburner/Gen5WLauncher/releases/tag/v0.6.8) (f02bd59) with the B5.13 Sonata branch. The theme remains a separate download. The application and NEMESIS package IDs are unchanged.

## B5.14

NEMESIS 0.6.8.1, Android versionCode 41. Requires NEMESIS 1.18 or later. The signed USB build uses the same signing identity as B5.13. A clean installation on another head unit has not been verified.

- Use the upstream Home activity, day/night behavior, live map integration and radio, Bluetooth, projection and Quiet Mode controllers. The official Android Auto Home Map component is included with its upstream defaults.
- Add the Sonata Quiet Mode shortcut on Apps 2 and Phone Projection Full Screen in Setup. Both use the upstream controllers. Change projection settings in PARK while stationary, then reconnect the phone.
- Preserve the Sonata grid icon and the separate Setup panel. Suppress duplicate Home requests, keep bounded timing logs and avoid repainting media while Home is paused.
- Filter stale widget events during source changes and USB disconnects. Try additional Android Auto artwork fields, ignore obsolete decodes and support local nature artwork overrides. Home can still show a station logo if that is all the head unit provides. B5.14 no longer writes diagnostic album thumbnails to disk.
- Long-press Bluetooth previous or next for the Sonata steering wheel route. Use Restore audio only if radio audio remains muted, after lowering the volume and confirming the prompt.
- Validation covers host simulations and package checks. Verify on the head unit before treating this build as a replacement for B5.13. CarPlay has not been road-tested.

## Earlier builds

**Source branch for owners and developers.** The upstream downloads linked from the main README do not include these changes. This build shares both the NEMESIS ID `gen5w.launcher` and Android package `com.gen5w.launcher` with the original. Do not install it alongside the original or assume an update signed by another key will work.

## B5.13

NEMESIS 0.6.5.7, Android versionCode 40. Bluetooth Audio test for the US Gen5W head unit. The B5.12 artwork diagnostic and retention limits remain active.

- The upstream [v0.6.5 controller](https://github.com/DVWburner/Gen5WLauncher/blob/e459f586c7cc62f86d8ffbddbbea1b298f148308/app/java/com/gen5w/launcher/media/NowPlayingController.java#L777-L833) requests a profile from BluetoothAdapter. A failed request can leave the flag set. B5.12 retried and dispatched one generic media key, but in a test session on one Sonata all 28 taps went through that fallback and the phone did not respond.
- Open a package-scoped connection to the Broadcom AVRCP controller in com.android.bluetooth. Use its toggle command regardless of stale widget play state. Send separate SEEK press and release calls through the OEM ModeManager for the arrows. Interface and key references from [Jacob Pantuso's CarMedia](https://github.com/JacobPantuso/ccnc-gen5w/blob/20e6562e48ff404d4b4e8e5183eb9eff05b17207/ccnc-common/java/dev/ccnc/common/CarMedia.java) ([MIT notice](ccnc-gen5w-LICENSE.txt)).
- For a manual comparison on Bluetooth only, hold a Home arrow to try CHANNEL_UP or CHANNEL_DOWN on device 5. A US Sonata trace recorded CHANNEL_UP on this device. Verify the mapping on the vehicle. No automatic second command follows a successful or uncertain send. Preserve the previous compatibility path when the native interface is unavailable for a short tap.
- While parked, unplug the projection adapter and play the middle song of a playlist. Test Home pause and resume, next and previous, then compare with the stock player and steering wheel. Logs 1.7 reports bt_oem_toggle, bt_seek_next/prev and bt_wheel_up/down along with play state and title change markers. A dispatch marker alone does not prove that the phone changed state. bluetooth.txt checks the available log buffers for selected OEM calls. Review all files before sharing.

## B5.12

NEMESIS 0.6.5.6, Android versionCode 39, versionName 0.6.5. Diagnostic build for parked tests.

- Bluetooth Home controls request the legacy BLUETOOTH permission for paired audio. Recover from rejected or stalled profile requests. Send AVRCP on the media worker. When unavailable or explicitly rejected, dispatch one system media key through HomeSwitcher. Do not repeat an ambiguous remote call. Track commands, dispatch outcomes and OEM state changes in launcher.txt. A sent command does not prove that the phone executed it. Test previous, pause, play and next on a local playlist.
- On accepted Android Auto widget updates, monitor the first 15 minutes per launcher process. Capture up to 24 recent changes in files/aa-art-b512. A new process replaces the previous set on its first accepted AA packet. Compare two tracks on one station and then a different station. Return to Home for each. Collect before restarting. Images may identify listening history. Review before sharing.
- Use the separate usb-sonata-logs 1.6 package. In Sonata-Logs-N/aa-art/index.csv, packet groups fields and track is a generation number that changes on title or source resets. selected=1 identifies the B5.11 candidate in that packet, not a display acknowledgement. Match aa_art_bound in launcher.txt by epoch_ms. PNGs are downsampled to at most 192 px. Check input_sha256 for encoded bytes and png_sha256 for the exported preview. URI fields are recorded by type only. No extra providers or URLs are opened. No titles, phone names or URI values are written to the sample index. OEM system logs can still contain personal data.
- Capture is best effort. Limits per packet are 96 keys, two nested Bundle levels, eight changed candidates and 4 MiB of input. Queue overload may skip packets. See queue_drops in the next row. A missing second image cannot rule out a separate proprietary channel.
- Run simulation/run.sh with the compiled Android and service classes and sh tests/usb-art.sh with the same fresh output directory. The Bluetooth and artwork tests use host doubles. Hardware verification is pending.

## B5.11

NEMESIS 0.6.5.5, Android versionCode 38, versionName 0.6.5.

Android Auto artwork can arrive as a byte array, a bitmap or a local URI. Retain valid art across partial time updates, accept a supported cover in a nested bundle and discard obsolete decode callbacks. A missing or failed cover can trigger one delayed widget refresh. The actual payload from the head unit still needs to be checked. Diagnostics 1.5 exports aa_art events, including ready and bound. Binding does not guarantee visibility on a specific theme.

The Android input report recorded a missing window focus and 31 queued events. Disable the separate Nemesis auto-launch entry for Gen5W Themes for a controlled test. Keep the default Home and HomeSwitcher. The package does not alter this setting or claim to fix the focus stall.

## B5.10

NEMESIS 0.6.5.4, Android versionCode 37, versionName 0.6.5. Test build for Gen5W.

- Match widget data, artwork and player controls to the last recognized OEM media mode. The US Sonata logs identify FM1 (2), SXM (13), Bluetooth streaming (54), GPM (116) and Nature Sounds (129). Mode extras and delivery to the app still need verification on hardware. An unknown mode releases the filter. A delayed Bluetooth packet can still affect firmware without mode notifications.
- Clear a projected card on USB detach while projection is selected, request fresh metadata and suppress late projection updates briefly. USB detach is a heuristic on units with multiple USB devices.
- Coalesce requests from Themes and the projection Home receiver. Retain the OEM priority check, default Home selection and recovery behavior. Reduce duplicate status and widget requests. Skip hidden Home view updates. Retry an invalid stream 33 volume reading at most once a second while it remains selected. Actual audio commands are unchanged.
- Record a bounded diagnostic history in two app-private files of up to 48 KiB each. Entries contain epoch milliseconds, elapsed milliseconds and an event code. They include Home, Themes, mode changes, rejected sources, slow IPC, UI delays and delayed key delivery to the launcher. Key values and media metadata are omitted. The app cannot identify a blocked window in another process.
- While parked, leave the phone paired, unplug the projection adapter, then test MODE through FM, SXM and Bluetooth. Check the Home label, artwork and controls against the audio. Reconnect Android Auto. Check Home, Open Home and the physical volume controls.
- For diagnosis use the separate USB collector in `usb-sonata-logs` (1.4). It exports launcher.txt and filtered system diagnostics in a new Sonata-Logs-N directory. Collect before restarting if safe. System logs can contain personal data. Review before sharing.

The intermittent hardware key stall remains under investigation. No OEM, Nemesis startup, or projection plug-in changes.

## B5.9

Gen5W Themes now opens Home without calling `finish()` explicitly during the transition. The previous call triggered a `GET_TASKS` security exception on a Gen5W head unit. The app requests no additional permissions. Audio polling, MODE handling and projection settings are unchanged. The cause of delayed volume and hardware controls is still unknown.

While parked, try Open Home from a fresh launch of Themes and again after opening Themes from Home. Verify that Home appears, that returning to Themes works, and that Activate & Go Home still loads the selected theme.

NEMESIS package 0.6.5.3, Android versionCode 36, versionName 0.6.5.

## B5.8

The Android and NEMESIS icons use the same theme-independent grid artwork.

Park and disconnect your phone or adapter. Open Setup in Atelier Gold r16
or Sonata Camel HEV r15. Wait for the status beside General. Tap Phone
Projection Full Screen once to change both Android Auto and Apple CarPlay
for the active driver. Other themes can use Gen5W Themes > Failsafe >
Phone Projection. Opening either page only reads the settings.

ON means both use full width. OFF means at least one allows the side panel.
If the initial settings differ, the first tap enables full width for both.
Wait for the verified status, then reconnect. Restart the head unit if needed.
A dash means no verified status. Tap again to refresh, without writing.
If a change fails, the service attempts to restore the original values for
the same profile. Check the status before reconnecting. A change to the
Home app does not undo these preferences. CarPlay still needs hardware tests.

This build requires left_right split layout, stepofspec 105, empty useppsettings
and existing binary system flags. The service checks the active driver before
writing the androidauto_ss_osd and carplay_ss_osd flags (_dr1, _dr2, or no suffix
for guest). OEM value 0 requests full width and 1 permits split screen.
NEMESIS package 0.6.5.2, Android versionCode 35, versionName 0.6.5.

## B5.6

Based on the v0.6.5 release and the radio changes in PR #15. Keeps the official launcher icon and NEMESIS icon settings. The Sonata themes are separate. EV Utility Mode is not a Sonata HEV test target.

## New since B5.1

- **Quiet Mode** appears below Media on the last apps page in Sonata Camel HEV 1.4.1 (r15) and Sonata Atelier Gold 1.5.0 (r16). No separate EQ app is needed. The tile leaves Home and Setup unchanged. It requires a compatible layout and an empty slot.
- **Sounds of Nature** searches for the original artwork in media metadata and installed OEM resources. While a scene plays, open Setup → SXM Info to see the available covers. If available, tap a cover to remember it for this scene or choose Auto to reset. No replacement photos are bundled.

### How Quiet Mode works

Tap once to move the factory fader fully forward. Tap again to restore the previous position saved for the current driver profile. If you had already moved the fader fully forward by hand and no previous position was saved, the first tap returns it to center. The control preserves left/right balance and does not change master volume. Rear speaker attenuation depends on the amplifier.

The tile reads back the position when the launcher resumes. **ON** means fully forward. **OFF** means any other confirmed position. If you see **Check** or a change was interrupted, verify Sound → Position while parked. Start at low volume and confirm the original position is restored.

## Radio and hybrid features

- The media tile can show FM/HD Radio and SiriusXM station logos when the head unit exposes them. Channel logos and album covers are different assets. The launcher requests the OEM ACCESS_RADIO permission.
- SiriusXM arrows can tune saved presets. The center button shows a speaker for radio and keeps Play/Pause for playback sources.
- On firmware without a user mute setter, the launcher tries a reversible volume change on a recognized radio source. It saves the previous level in memory after reading back zero. A second tap on the same source and stream restores that level if the volume is still zero. Changing sources or restarting the launcher can leave the volume at zero. Use the volume knob if the displayed volume is zero.
- Hybrid themes can show average fuel economy and the available secondary reading, including drive average. The code resolves named HEV flags at runtime.
- Themes can expose the radio status dialog with the `sxm_info` action.

## Validation and limitations

B5.9 requires hardware testing. B5.4 was owner-tested on one 2023 Hyundai Sonata Hybrid Limited (US, Bose, SiriusXM). CarPlay, other trims and other vehicles remain unverified. OEM artwork availability and fader access depend on firmware. The original HomeSwitcher failsafe remains enabled.

Intermittent Android Auto disconnects and an incorrect −40 °C outside temperature after returning to Home have been reported. The cause is still under investigation. B5.9 includes no fix for these symptoms.

## Development

For the Windows package build, follow the upstream README. The HKMC definitions under `stubs/` are for compilation and host tests only. The head unit provides the actual classes. Do not ship the stubs in the APK. Keep signing keys outside version control. A locally generated certificate will differ from an existing installation signed by another key.

On macOS or Linux, put JDK 17 on PATH and set ANDROID_JAR to the full path of the Android 28 platform jar. Run `bash scripts/test-radio.sh` from the repository root. This compiles the app and service and runs the HEV and radio simulations without installing anything. Synthetic style IDs are used for host compilation only. The hardware and Failsafe behavior still require on-device verification.

To test the menu and artwork reader too, pass one or more compatible theme ZIPs to the same script. The ZIPs stay local.

```sh
bash scripts/test-radio.sh /path/to/sonata-atelier-gold_v1.5.0_r16.zip
```

The tests exercise 420 fader and balance combinations with a simulated amplifier, including a restart between activation and restore. The optional checks verify tile placement, duplicate prevention and cover selection with simulated OEM packages.
