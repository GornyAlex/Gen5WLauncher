# Sonata Hybrid • RadioArt HEV B5.4

This development branch starts from DVWburner/Gen5WLauncher v0.6.3 (d8b3594). The theme remains a separate download. The application and NEMESIS package IDs are unchanged.

**Source branch for owners and developers.** The upstream downloads linked from the main README do not include these changes. This build shares both the NEMESIS ID `gen5w.launcher` and Android package `com.gen5w.launcher` with the original. Do not install it alongside the original or assume an update signed by another key will work.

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

Owner-tested on one 2023 Hyundai Sonata Hybrid Limited (US, Bose, SiriusXM). CarPlay, other trims and other vehicles remain unverified. OEM artwork availability and fader access depend on firmware. The original HomeSwitcher failsafe remains enabled.

Intermittent Android Auto disconnects and an incorrect −40 °C outside temperature after returning to Home have been reported. The cause is still under investigation. B5.4 includes no fix for these symptoms.

## Development

For the Windows package build, follow the upstream README. The HKMC definitions under `stubs/` are for compilation and host tests only. The head unit provides the actual classes. Do not ship the stubs in the APK. Keep signing keys outside version control. A locally generated certificate will differ from an existing installation signed by another key.

On macOS or Linux, put JDK 17 on PATH and set ANDROID_JAR to the full path of the Android 28 platform jar. Run `bash scripts/test-radio.sh` from the repository root. This compiles the app and service and runs the HEV and radio simulations without installing anything. Synthetic style IDs are used for host compilation only. The hardware and Failsafe behavior still require on-device verification.

To test the menu and artwork reader too, pass one or more compatible theme ZIPs to the same script. The ZIPs stay local.

```sh
bash scripts/test-radio.sh /path/to/sonata-atelier-gold_v1.5.0_r16.zip
```

The tests exercise 420 fader and balance combinations with a simulated amplifier, including a restart between activation and restore. The optional checks verify tile placement, duplicate prevention and cover selection with simulated OEM packages.
