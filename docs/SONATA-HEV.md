# Sonata Hybrid radio and fuel economy • B5.1

This development branch starts from DVWburner/Gen5WLauncher v0.6.3 (d8b3594). The theme remains a separate download. The application and NEMESIS package IDs are unchanged.

## What changed

- The media tile can show FM/HD Radio and SiriusXM station logos when the head unit exposes them. Channel logos and album covers are different assets. The launcher requests the OEM ACCESS_RADIO permission.
- SiriusXM arrows can tune saved presets. The center button shows a speaker for radio and keeps Play/Pause for playback sources.
- On firmware without a user mute setter, the launcher tries a reversible volume change on a recognized radio source. It saves the previous level in memory after reading back zero. A second tap on the same source and stream restores that level if the volume is still zero. Changing sources or restarting the launcher can leave the volume at zero. Use the volume knob if the displayed volume is zero.
- Hybrid themes can show average fuel economy and the available secondary reading, including drive average. The code resolves named HEV flags at runtime.
- Themes can expose the radio status dialog with the `sxm_info` action.

## Validation and limitations

A 2023 US Hyundai Sonata Hybrid Limited with Bose and SiriusXM was used to check station logos, preset navigation, fuel economy and FM volume restoration. CarPlay and other vehicles have not been road-tested. The available evidence for a switch back to stock Home showed the existing boot-strike failsafe. Boot stability after confirmation remains unverified. This branch leaves that protection intact and excludes the experimental B6 nature artwork.

## Development

For the Windows package build, follow the upstream README. The HKMC definitions under `stubs/` are for compilation and host tests only. The head unit provides the actual classes. Do not ship the stubs in the APK. Keep signing keys outside version control. A locally generated certificate will differ from an existing installation signed by another key.

On macOS or Linux, put JDK 17 on PATH and set ANDROID_JAR to the full path of the Android 28 platform jar. Run `bash scripts/test-radio.sh` from the repository root. This compiles the app and service and runs the HEV and radio simulations without installing anything. Synthetic style IDs are used for host compilation only. The hardware and Failsafe behavior still require on-device verification.
