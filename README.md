![ZWrap](assets/banner.webp)

A fast, no-nonsense archive manager and file browser for Android. Create,
open, and extract archives right on your phone, fully offline.

ZWrap is built for people who manage a lot of files on their phone and want
everything in one place: your internal storage, SD card, and USB drive, with
serious archive support on top. No account, no ads, and no internet
permission, so nothing you do in the app ever leaves your device.

> **Early development:** ZWrap is still being built and tested, and there is
> no public release yet. Expect rough edges, and keep a backup of anything
> important before moving or deleting files with it.

## Features

### Archives

- Create **7z, zip, tar, gzip, xz, bzip2, and zstd** archives. The stream
  formats (gzip, xz, bzip2, zstd) wrap your selection in a tar first, so
  you get `archive.tar.gz`, `archive.tar.zst`, and so on.
- Open and extract a wide range of formats, including **rar, iso, cab,
  dmg, wim, deb, rpm, arj, lzh, xar, chm, cpio, apk, and jar**, powered by
  the 7-Zip engine
- Browse what's inside an archive before extracting it
- Password protection for 7z and zip, including encrypted file names in 7z
  so nobody can even see what's inside without the password
- Split large archives into smaller volumes, handy for upload limits
- Compression levels from store-only to maximum
- Test an archive's integrity to check for corruption
- Extract here, or into a folder named after the archive, with your choice
  of skipping, overwriting, or renaming files that already exist
- Quick actions to compress any file or folder straight to `.zip` or `.7z`
- Safety checks on extraction: archives can't write outside the folder you
  picked, no matter how they were crafted, and absurd expansion sizes are
  refused before anything is written

### File browser

- Internal storage, SD card, and USB drive shown side by side, and they all
  stay listed when plugged in at the same time
- Copy, cut, paste, rename, delete, and share files and folders. Existing
  files are never overwritten silently.
- Create new folders, files, and archives from one button
- Tap a file to get its actions: open, install (for APKs), compress, share,
  and more
- Search the current folder and everything below it, with filters for
  folders, APKs, archives, audio, documents, images, and video
- Detailed, compact, and grid views, plus sorting by name, size, date, or
  type, with folders always on top
- Bookmarks and shortcuts for Download, Documents, DCIM, Pictures, Music,
  and Movies
- Pull down to refresh when you plug in a drive or files change
- Item counts, file sizes, dates, and free space always visible
- Light and dark themes, springy menus and dialogs, and support for
  high-refresh-rate displays up to 120 Hz where the device allows it

### Privacy and access

- **No internet permission.** ZWrap cannot phone home, show ads, or upload
  your files. Everything happens on your device.
- Full storage access is optional but recommended on Android 11 and newer,
  so ZWrap can browse and manage files anywhere, like a classic file
  manager. Without it, you can still open folders through Android's
  built-in folder picker, read-only.
- Optional root access for browsing system folders, only if your phone is
  rooted and you turn it on yourself in Settings.

## Requirements

- Android 7.0 or newer. On Android 7 to 9, full storage access isn't wired
  up yet, so browsing shared storage is limited for now.
- Built for modern Android, including Android 17, with edge-to-edge layout
  and predictive back gestures

## Download

There is no public release yet. ZWrap is under active development, and the
first release will be published here on GitHub when it's ready for everyday
use.

Want to try it early? Test builds are posted on Telegram at
[@zwrap_ci](https://t.me/zwrap_ci) as soon as they're built. They're
signed with the same key as future releases, so you can update in place.
Just remember they're test builds, so keep a backup of anything important.

Pick the file that matches your phone:

- **arm64-v8a** for almost every modern phone
- **armeabi-v7a** for older 32-bit phones
- **x86_64 / x86** for emulators and Intel-based devices
- **universal** if you're not sure; it works everywhere but is bigger

Each build also ships a `SHA256SUMS.txt` so you can verify your download.

## Good to know

- Creating RAR archives isn't possible. RAR is a proprietary format, and
  only the official RAR tools are allowed to create it. ZWrap can open and
  extract RAR files just fine.
- Passwords aren't supported for tar and the stream formats (gzip, xz,
  bzip2, zstd), because those formats have no password feature. Use 7z or
  zip when you need a password. Split volumes aren't supported for zstd.
- Creating an archive with a name that already exists is refused instead
  of silently updating the old file. Rename or delete the old one first.
- Folders opened through Android's folder picker are read-only for now.
  Grant full storage access if you want to copy, move, or delete files.
- Root mode is for browsing system folders. File operations inside root
  paths are still limited.
- Long operations don't show a progress bar yet, and can't be cancelled
  mid-way. This is planned.

## License

ZWrap is free and open-source software under the
[GNU General Public License v3.0](LICENSE).

Archive handling is powered by [7-Zip](https://www.7-zip.org) (LGPL) and
[Zstandard](https://github.com/facebook/zstd) (BSD), fetched from their
official releases at build time.
