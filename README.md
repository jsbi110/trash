# auto yt-dlp

Android application for advanced yt-dlp download automation.

## App identity
- App name: **auto yt-dlp**
- Launcher icon: solid black square with simple white `yt-dlp` lettering; no extra illustration or decoration.

## Product direction
The app is designed for power users while automating format discovery and option configuration:
1. Enter one or more media URLs.
2. Analyze each URL and inspect the formats, codecs, containers, subtitles, and available metadata reported by yt-dlp.
3. Browse all available download option groups, with expand/collapse controls for each group and global expand/collapse.
4. Configure detailed video, audio, subtitle, thumbnail, metadata, playlist, post-processing, and network options based on the analyzed media.
5. Choose the download destination beside the Download action and run the job.

Video and audio streams must be selectable independently when the source provides separate streams. Compatibility and FFmpeg merge capability must be checked rather than inferred from file extensions alone. Audio-only downloads expose audio-specific codec and quality controls.

## Development status
Initial repository setup. Implementation and Android build automation are next.