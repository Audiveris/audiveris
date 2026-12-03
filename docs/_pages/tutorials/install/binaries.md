---
layout: default
title: Installing from binaries
nav_order: 2
parent: Installation
---
# Installing from binaries
{: .no_toc }

---
Table of contents
{: .no_toc .text-epsilon }
1. TOC
{:toc}
---
## Installers

Since version 5.5, Audiveris has provided installers for Windows, Linux and macOS.

These installers are based on the same structure:
1. The application comes with its own Java Runtime Environment (JRE).
Therefore, there is no need for the user to install a specific JRE.
2. The application comes with *no* pre-installed OCR languages,
but offers a [runtime dialog box](../../guides/main/languages.md) allowing the user to install
any desired OCR language(s).
The application is then responsible for picking up the right version of the language files
on the Tesseract site and for installing them in the user environment.

The installers can be downloaded from the assets section of a recent release
available on the Audiveris [releases page](https://github.com/Audiveris/audiveris/releases).

There are other ways, perhaps more convenient, to install the application.
They are described later in this chapter:
- For Windows, one can use [winget](#windows-community-repository)
or [scoop](#windows-scoop-extras) which, behind the scene, retrieve the Windows installers,
- For Linux, one can use [flatpak](#linuxflatpak-installer) which uses a specific installer.

On the Audiveris [releases page](https://github.com/Audiveris/audiveris/releases),
the installers file names are formatted as:
```
 Audiveris-<version>-<OS>-<Architecture>
```

For example, the assets of the [5.7.0 release](https://github.com/Audiveris/audiveris/releases/tag/5.7.0)
contain these files:

| File name | Size | Role | Option | Architecture |
| :---      | :--- | :--- | :--- | :--- |
| **Audiveris-5.7.0-macosx-arm64.dmg** | 66.5 MB | macOS installer|     | arm64 |
| **Audiveris-5.7.0-macosx-x86_64.dmg** | 68.2 MB | macOS installer |   | x86_64 |
| **Audiveris-5.7.0-ubuntu22.04-x86_64.deb** | 62.7 MB | Linux installer | 22.04 | x86_64 |
| **Audiveris-5.7.0-ubuntu24.04-x86_64.deb** | 62.5 MB | Linux installer | 24.04 | x86_64 |
| **Audiveris-5.7.0-windows-x86_64.msi** | 66.3 MB   | Windows installer |       | x86_64 |
| **Audiveris-5.7.0-windowsConsole-x86_64.msi** | 66.3 MB   | Windows installer | Console | x86_64 |
| **Audiveris_Handbook-5.7.0.pdf** | 12.9 MB   | PDF manual |  |  |
| **Audiveris_Schemas_Doc-5.7.0.zip** | 1 MB   | Developer doc |  |  |

Remarks:
- for **macOS**, two different installers are provided:
  - One for the `arm64` architecture
  - One for the `x86_64` architecture
- for **Linux**, installers are provided for two Ubuntu versions:
  - Old `22.04`
  - New `24.04`
- for **Windows**, two installers are provided:
  - One without console, which displays just the graphic user interface. This is the recommended variant.
  - One with console, where a Terminal window is launched together with the graphic user interface.
  This variant can be useful to display error messages.
- The **PDF** version of the Audiveris **handbook** can be useful if you don't have permanent Internet access,
as its content is identical to the [online version](https://audiveris.github.io/audiveris/).
- The **Schemas_Doc** is meant for the developers. It documents the entities `Book`, `Sheet` and `PlayList` which compose the Audiveris `.omr` project files.

The downloaded installer file will be used to install the application in the target OS,
as detailed in the following sections.

{: .note :}
Once the application is launched, OCR languages can be downloaded directly from within the Audiveris application.
See the [OCR languages](../../guides/main/languages.md) section.

## Windows Community Repository

Since release 5.9 and thanks to [Matthew Watkins suggestion](https://github.com/Audiveris/audiveris/issues/868),
Audiveris is available on the Windows community repository.

Anybody can try this command in a terminal window:
```
winget show Audiveris
```

which gives (as of this writing):
```
Version: 5.8.1
Publisher: audiveris.org
Description: Optical Music Recognition
License: AGPLv3
Installer:
  Installer Type: wix
  Installer Locale: en-US
  Installer Url: https://github.com/Audiveris/audiveris/releases/download/5.8.1/Audiveris-5.8.1-windows
-x86_64.msi
  Installer SHA256: 0bafcdf120a7c4bece0edc95f295611493c4550a7fa3b67108f880ec25b18716
  Offline Distribution Supported: true
```

### Installation

In a terminal window, enter this command:
```
winget install Audiveris
```

which gives (after being prompted for confirmation by the User Account Control):
```
Found Audiveris [audiveris.org.Audiveris] Version 5.8.1
This application is licensed to you by its owner.
Microsoft is not responsible for, nor does it grant any licenses to, third-party packages.
Downloading https://github.com/Audiveris/audiveris/releases/download/5.8.1/Audiveris-5.8.1-windows-x86_64.msi
  ██████████████████████████████  68.0 MB / 68.0 MB
Successfully verified installer hash
Starting package install...
Successfully installed
```
Note: The WinGet command references the Audiveris Windows installation file available in the release resources on GitHub.
However, running WinGet does not raise any additional questions regarding unrecognized app,
the license agreement, the installation folder, or shortcuts.

There is no shortcut in the start menu, just a shortcut on the desktop.

### Running

The application can be launched in different ways:

| Way  | Illustration |
| :--- | :---         |
| Double-clicking on the Audiveris icon located on Windows **desktop** | ![](../../assets/images/windows_desktop_shortcut.png) |
| Entering Audiveris in the Windows **search area** and selecting an action | ![](../../assets/images/windows_search_area.png) |
| Double-clicking on a **`.omr` file**, since the `.omr` file extension (which represents a  Book) has been associated with Audiveris application | ![](../../assets/images/windows_book_file.png) |
| In a terminal window, entering a **command**  referring to the program location | "C:\Program Files\Audiveris\Audiveris.exe" `<potential arguments>` |
 
Again, since the application is installed by WinGet, it will not generate any alerts from the antivirus.

### Uninstallation

In a terminal window, enter this command:
```
winget uninstall Audiveris
```

This will give (after being prompted for confirmation by the User Account Control):
```
Found Audiveris [audiveris.org.Audiveris]
Starting package uninstall...
Successfully uninstalled
```
## Windows Scoop Extras

Since the 5.10 release, 
following [ResurFace382500000 request](https://github.com/Audiveris/audiveris/issues/876),
Audiveris is published on the [Scoop Extras bucket](https://github.com/ScoopInstaller/Extras),
making it available via this command-line installer.

### Installation

From a Windows terminal, enter these commands:

```sh
# (If you have not yet added the Extras bucket)
scoop bucket add extras

# Searching for audiveris
scoop search audiveris
```
then
```sh
# This installs audiveris from the Extras bucket
scoop install audiveris
```
To check installation:
```sh
# Check that audiveris now appears in the list of installed applications
scoop list
```

### Running

```sh
# Print version and exit
audiveris -version
```
```sh
# Print command line help and exit
audiveris -help
```
```sh
# Transcribe a score in batch
audiveris -batch -transcribe <some_image_file>
```
```sh
# Launch the audiveris GUI
audiveris
```
```sh
# Launch the audiveris GUI on some file (image or .omr file)
audiveris <some_file>
```

### Uninstallation

```sh
# That's all folks!
scoop uninstall audiveris
```

## Windows

This describes the manual installation, starting from a downloaded installer file.

### Installation

Double-click the `Audiveris-<version>-windows-x86_64.msi` file in your `Downloads` folder (or wherever it’s saved).

| Action                                                                                                                            | Dialog                                              |
| :---                                                                                                                              | :---                                                |
| A double-click has opened the `Audiveris Setup` dialog box                                                                        | ![](../../assets/images/windows_install.png)        |
| The license agreement is displayed. If you agree, tick the checkbox and then click on `Next`                                      | ![](../../assets/images/windows_license.png)        |
| The default installation folder can be changed if desired                                                                         | ![](../../assets/images/windows_install_folder.png) |
| By default, the installer creates a shortcut on the desktop and one in the Windows start menu                                     | ![](../../assets/images/windows_shortcuts.png)      |
| The installation is now ready                                                                                                     | ![](../../assets/images/windows_install_do.png)     |
| You may get an alert from Windows User Account Control, since Audiveris is not from a "known" publisher. Click on `Yes` to allow. | ![](../../assets/images/windows_uac.png)            |
| The installation is finished                                                                                                      | ![](../../assets/images/windows_install_finish.png) |

### Running

The application can be launched in a variety of ways:

| Action                                                                                                                                        | Illustration                                                       |
| :---                                                                                                                                          | :---                                                               |
| Opening the Windows **start menu** and selecting the Audiveris icon                                                                           | ![](../../assets/images/windows_start_menu.png)                    |
| Double-clicking on the Audiveris icon located on Windows **desktop**                                                                          | ![](../../assets/images/windows_desktop_shortcut.png)              |
| Double-clicking on a **`.omr` file**, since the `.omr` file extension (which represents a  Book) is associated with the Audiveris application | ![](../../assets/images/windows_book_file.png)                     |
| In a terminal window, entering a **command**  referring to the program location                                                                | "C:\Program Files\Audiveris\Audiveris.exe" `<potential arguments>` |

The very first time Audiveris is launched some anti-virus software may get in the way:

| Event | Illustration |
| :---  | :---         |
| The anti-virus has detected a suspicious file | ![](../../assets/images/windows_suspicious.png) |
| The file looks safe, end of the check.  | ![](../../assets/images/windows_safe.png) |

### Notes

Some users have encountered the error "***Failed to launch JVM***" and it is reported [here](https://github.com/Audiveris/audiveris/issues/818).

This is reportedly related to something called "Assistive Technology".
It is documented in this article [https://www.papercut.com/kb/Main/AssistiveTechnologynotfound](https://www.papercut.com/kb/Main/AssistiveTechnologynotfound)
which provides a solution, copied *verbatim* below.

The best fix for this problem is to disable the Access Bridge technology in the Java configuration files. To do this, follow these steps:

1. Navigate to C:\Users\<username>
2. Open the file called .accessibility.properties using a standard text editor (Notepad is fine)
3. Find the following lines in the config:
⋅⋅⋅⋅* assistive_technologies=com.sun.java.accessibility.AccessBridge
⋅⋅⋅⋅* screen_magnifier_present=true
4. Add a hashmark (#) in front of theses lines
5. Save your changes to the file

### Uninstallation

To uninstall the program, open `Windows Settings`
(keyboard shortcut is `Windows + I`), and select the `Apps & features` section.

| Action                                                                                  | Illustration                                   |
| :---                                                                                    | :---                                           |
| In `Apps & features`, look for the Audiveris item and then press the `Uninstall` button | ![](../../assets/images/windows_uninstall.png) |

## Linux

### Installation

Remark: A double-click on the `.deb` installer file would result in the opening of the `App Center`
which would report on Audiveris as being potentially unsafe, etc.

Instead, in a terminal, use a command like:
```sh
$ sudo apt install /path/to/Audiveris-<version>-ubuntu<osversion>-x86_64.deb
```

This installs the application in the target folder:
```
/opt/audiveris/
```

Which is organized as follows:
```
/opt/audiveris
 ├── bin
 │   └── Audiveris
 ├── lib
 │   └── ...
 └── share
     └── ...
```

### Running

In a terminal, use a command like:
```sh
$ /opt/audiveris/bin/Audiveris <potential arguments>
```

### Uninstallation

In a terminal, use one of these commands:
```sh
# To just uninstall
$ sudo apt remove audiveris

# To remove the application, including configuration files
$ sudo apt purge audiveris
```

## Linux/Flatpak installer

### Installation

The Audiveris installer for Linux uses the Flatpak utility and is hosted on the standard Flathub repository.

On the [Flathub site](https://flathub.org/), you can enter "audiveris" in the search field.
Or you can go directly to the [https://flathub.org/apps/org.audiveris.audiveris](https://flathub.org/apps/org.audiveris.audiveris) page.

For a manual install, you can use:
```sh
$ flatpak install flathub org.audiveris.audiveris
```
### Running

To launch the application, run the command:
```sh
$ flatpak run org.audiveris.audiveris
```

### Uninstallation

In a terminal, use one of these commands:
```sh
# To just uninstall
$ flatpak uninstall org.audiveris.audiveris

# To also remove the user data (configuration, logs, cache) kept in $HOME/.var/app/org.audiveris.audiveris
$ flatpak uninstall --delete-data org.audiveris.audiveris
```


## macOS installer

This section explains how to install and run the Audiveris application on macOS using the provided DMG installer. Since the installer is not signed with an Apple Developer certificate, you'll need to adjust your macOS privacy settings to allow it to run.

### Installation

1. **Obtain the proper DMG File for your architecture**
    - Download the proper `.dmg` file, that is either  `Audiveris-<version>-macosx-arm64.dmg` or  `Audiveris-<version>-macosx-x86_64.dmg`, from the source (e.g., a contributor or repository release).

2. **Open the DMG**
    - Double-click the chosen `.dmg` file. This mounts the installer as a virtual disk on your desktop or in Finder.

3. **Install the Application**
    - Inside the mounted DMG, you’ll see `Audiveris.app`. Drag this file to your **Applications** folder to install it.
    - Once copied, you can eject the DMG by clicking the eject icon next to it in Finder or dragging it to the trash.

### Running

Since the app is not signed, macOS will block it by default. To allow it to run, follow these steps:

1. **Launch the App**
    - Go to your **Applications** folder and double-click `Audiveris.app`.
    - You’ll likely see a warning: *"“Audiveris” cannot be opened because it is from an unidentified developer."*
    - On MacOS Tahoe, you will see a screen as below.  Press "Done"
    - <img width="275" height="288" alt="Image" src="https://github.com/user-attachments/assets/e77482ad-0203-4181-a975-764dd64770f6" />

2. **Adjust Privacy Settings**
    - Open **System Preferences** (or **System Settings** on macOS Ventura and later):
        - Click the Apple menu (&#63743;) > **System Preferences** > **Security & Privacy** > **General** tab.
    - At the bottom, you’ll see a message: *“Audiveris” was blocked from use because it is not from an identified developer.*
    - Click **"Open Anyway"** to allow the app to run.
    - <img width="700" height="119" alt="Image" src="https://github.com/user-attachments/assets/b9c5801e-a271-4891-9e41-65fe0eb4e1bd" />

3. **Launch the App Again**
    - Double-click `Audiveris.app` again. You may see one final prompt asking for confirmation—click **"Open"**.
    - The app should now launch successfully.

### Notes

- **Unsigned App**: The lack of a signature is due to the installer not being created with an Apple Developer account. This is a one-time adjustment; once approved, macOS will remember your choice.
- **Troubleshooting**: If the app still won’t open, ensure you’ve completed the adjust privacy settings step. For persistent issues, contact the provider or check the Audiveris documentation.

### Uninstallation

Drag `Audiveris.app` from your **Applications** folder to the **Trash**, then empty the Trash.

This does not remove the user configuration folder, `$HOME/Library/Application Support/AudiverisLtd/audiveris`.
You can delete it as well if you no longer need it
(see the [Essential folders](../../reference/folders/essential.md) section).
